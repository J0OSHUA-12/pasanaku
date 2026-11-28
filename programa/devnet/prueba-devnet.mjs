// Prueba de punta a punta en Devnet: la historia del video con el programa desplegado.
// Ana crea un grupo de 3; Carlos (turno 0) cobra primero; en la ronda 1 Carlos no paga,
// vence la ronda y su garantía cubre el aporte para que Beto cobre igual.
//
// Uso (en WSL):  cd programa/devnet && npm install && node prueba-devnet.mjs
// Variables opcionales: RPC_URL, WALLET (por defecto ~/.config/solana/id.json), DURACION (segundos).

import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";
import anchor from "@anchor-lang/core";
const { AnchorProvider, BN, Program } = anchor; // el paquete es CommonJS: no tiene exports con nombre en ESM
import {
  Connection,
  Keypair,
  LAMPORTS_PER_SOL,
  PublicKey,
  SystemProgram,
  Transaction,
  VersionedTransaction,
  sendAndConfirmTransaction,
} from "@solana/web3.js";
import {
  TOKEN_PROGRAM_ID,
  createMint,
  getAccount,
  getOrCreateAssociatedTokenAccount,
  mintTo,
} from "@solana/spl-token";

const aqui = path.dirname(fileURLToPath(import.meta.url));
const RPC_URL = process.env.RPC_URL ?? "https://api.devnet.solana.com";
const WALLET = process.env.WALLET ?? path.join(os.homedir(), ".config/solana/id.json");
const DURACION = Number(process.env.DURACION ?? 20);
const UNO = 1_000_000n; // 1 token de 6 decimales

if (!RPC_URL.includes("devnet")) throw new Error("Esta prueba solo corre en Devnet");

const idl = JSON.parse(fs.readFileSync(path.join(aqui, "../idl/pasanaku.json"), "utf8"));
const connection = new Connection(RPC_URL, "confirmed");
const pagador = Keypair.fromSecretKey(Uint8Array.from(JSON.parse(fs.readFileSync(WALLET, "utf8"))));

// Una wallet mínima para el provider de Anchor.
function walletDe(kp) {
  const firmar = (tx) => {
    if (tx instanceof VersionedTransaction) tx.sign([kp]);
    else tx.partialSign(kp);
    return tx;
  };
  return {
    publicKey: kp.publicKey,
    payer: kp,
    signTransaction: async (tx) => firmar(tx),
    signAllTransactions: async (txs) => txs.map(firmar),
  };
}

// Cada persona firma y paga sus propias transacciones, como en la app.
function programaPara(kp) {
  const provider = new AnchorProvider(connection, walletDe(kp), { commitment: "confirmed" });
  return new Program(idl, provider);
}

const programId = new PublicKey(idl.address);
const pdaGrupo = (creador, id) =>
  PublicKey.findProgramAddressSync(
    [Buffer.from("grupo"), creador.toBuffer(), new BN(id).toArrayLike(Buffer, "le", 8)],
    programId,
  )[0];
const pdaBoveda = (grupo) =>
  PublicKey.findProgramAddressSync([Buffer.from("boveda"), grupo.toBuffer()], programId)[0];

const saldo = async (cuenta) => (await getAccount(connection, cuenta)).amount;
const dormir = (ms) => new Promise((r) => setTimeout(r, ms));
// El RPC público de Devnet corta con 429 si mandamos muy seguido: pausa después de cada transacción.
const PAUSA = Number(process.env.PAUSA ?? 2500);
const conPausa = async (promesa) => {
  const r = await promesa;
  await dormir(PAUSA);
  return r;
};
const enlace = (firma) => `https://explorer.solana.com/tx/${firma}?cluster=devnet`;
function verificar(cond, msg) {
  if (!cond) throw new Error("FALLÓ: " + msg);
  console.log("  ✔", msg);
}

async function main() {
  console.log("Programa:", programId.toBase58());
  console.log("Pagador: ", pagador.publicKey.toBase58(), "saldo", (await connection.getBalance(pagador.publicKey)) / LAMPORTS_PER_SOL, "SOL");

  // 1. Token de prueba y tres personas con SOL para comisiones y 10 tokens cada una.
  const mint = await createMint(connection, pagador, pagador.publicKey, null, 6);
  console.log("Token de prueba:", mint.toBase58());
  const personas = {};
  for (const nombre of ["Ana", "Carlos", "Beto"]) {
    const kp = Keypair.generate();
    await sendAndConfirmTransaction(
      connection,
      new Transaction().add(SystemProgram.transfer({ fromPubkey: pagador.publicKey, toPubkey: kp.publicKey, lamports: 0.01 * LAMPORTS_PER_SOL })),
      [pagador],
    );
    const ata = await getOrCreateAssociatedTokenAccount(connection, pagador, mint, kp.publicKey);
    await mintTo(connection, pagador, mint, ata.address, pagador, 10n * UNO);
    personas[nombre] = { kp, cuenta: ata.address, prog: programaPara(kp) };
    console.log(`  ${nombre}: ${kp.publicKey.toBase58()}`);
    await dormir(PAUSA);
  }
  const { Ana: ana, Carlos: carlos, Beto: beto } = personas;

  // 2. Ana crea el grupo.
  const id = Date.now();
  const grupo = pdaGrupo(ana.kp.publicKey, id);
  const boveda = pdaBoveda(grupo);
  let firma = await ana.prog.methods
    .crearGrupo(new BN(id), new BN(UNO.toString()), 3, new BN(DURACION), { turnoElegido: {} }, 0)
    .accountsPartial({
      creador: ana.kp.publicKey,
      grupo,
      mint,
      boveda,
      tokenProgram: TOKEN_PROGRAM_ID,
      systemProgram: SystemProgram.programId,
    })
    .rpc();
  console.log("\ncrear_grupo:", enlace(firma));
  console.log("Grupo:", grupo.toBase58());
  await dormir(PAUSA);

  // 3. Se unen: Carlos turno 0, Beto turno 1, Ana turno 2.
  const unirse = (p, nombre, turno) =>
    conPausa(
      p.prog.methods
        .unirse(nombre, turno)
        .accountsPartial({ miembro: p.kp.publicKey, grupo, mint, boveda, cuentaMiembro: p.cuenta, tokenProgram: TOKEN_PROGRAM_ID })
        .rpc(),
    );
  console.log("unirse Carlos:", enlace(await unirse(carlos, "Carlos", 0)));
  console.log("unirse Beto:  ", enlace(await unirse(beto, "Beto", 1)));
  console.log("unirse Ana:   ", enlace(await unirse(ana, "Ana", 2)));

  let g = await ana.prog.account.grupo.fetch(grupo);
  verificar("activo" in g.estado, "el grupo se activó al llenarse");
  verificar(g.miembros.map((m) => m.garantia.toString()).join(",") === "2000000,1000000,2000000", "garantías 2, 1 y 2");
  verificar((await saldo(boveda)) === 5n * UNO, "la bóveda tiene las 5 de garantía");

  // 4. Ronda 0: pagan todos; Carlos paga último y cobra en la misma transacción.
  const aportar = (p, beneficiario, ronda) =>
    conPausa(
      p.prog.methods
        .aportar(ronda)
        .accountsPartial({ miembro: p.kp.publicKey, grupo, mint, boveda, cuentaMiembro: p.cuenta, cuentaBeneficiario: beneficiario.cuenta, tokenProgram: TOKEN_PROGRAM_ID })
        .rpc(),
    );
  console.log("\nRonda 0");
  console.log("aportar Beto:  ", enlace(await aportar(beto, carlos, 0)));
  console.log("aportar Ana:   ", enlace(await aportar(ana, carlos, 0)));
  console.log("aportar Carlos:", enlace(await aportar(carlos, carlos, 0)));
  verificar((await saldo(carlos.cuenta)) === 10n * UNO, "Carlos: 10 − 2 garantía − 1 aporte + 3 pozo = 10");

  // 5. Ronda 1: Carlos desaparece. Ana y Beto pagan; vence la ronda y Beto cubre al moroso.
  console.log("\nRonda 1 (Carlos no paga)");
  console.log("aportar Ana: ", enlace(await aportar(ana, beto, 1)));
  console.log("aportar Beto:", enlace(await aportar(beto, beto, 1)));
  g = await ana.prog.account.grupo.fetch(grupo);
  const fin = g.finRonda.toNumber();
  process.stdout.write(`esperando a que venza la ronda (${DURACION} s)`);
  for (;;) {
    const t = await connection.getBlockTime(await connection.getSlot());
    if (t !== null && t >= fin) break;
    process.stdout.write(".");
    await dormir(PAUSA);
  }
  console.log();
  const antesBeto = await saldo(beto.cuenta);
  firma = await beto.prog.methods
    .cubrirMoroso(1)
    .accountsPartial({ llamador: beto.kp.publicKey, grupo, mint, boveda, cuentaBeneficiario: beto.cuenta, tokenProgram: TOKEN_PROGRAM_ID })
    .rpc();
  console.log("cubrir_moroso:", enlace(firma));
  verificar((await saldo(beto.cuenta)) - antesBeto === 3n * UNO, "Beto cobró 3 aunque Carlos no pagó");
  g = await ana.prog.account.grupo.fetch(grupo);
  verificar(g.miembros[0].garantia.toString() === "1000000" && g.miembros[0].vecesMoroso === 1, "a Carlos se le descontó 1 de su garantía y quedó marcado como moroso");
  verificar(g.rondaActual === 2, "el grupo pasó a la ronda 2");

  console.log("\nTODO OK en Devnet. Grupo:", `https://explorer.solana.com/address/${grupo.toBase58()}?cluster=devnet`);
}

main().catch((e) => {
  console.error(e);
  if (e.logs) console.error(e.logs.join("\n"));
  process.exit(1);
});
