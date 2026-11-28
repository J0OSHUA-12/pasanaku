// Prueba en Devnet de la pieza 2: grupo en modo Sorteo de punta a punta.
// Beto entra y se sale (recupera su garantía), vuelve; al llenarse se sortean los turnos con el hash
// de un slot futuro, se verifica el sorteo contra la sysvar SlotHashes de la red, se juegan las
// 3 rondas y al final cada uno retira su garantía: la bóveda queda en cero.
//
// Uso (en WSL):  cd programa/devnet && npm install && node prueba-sorteo.mjs
// Variables opcionales: RPC_URL, WALLET (por defecto ~/.config/solana/id.json), PAUSA (ms).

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
  SYSVAR_SLOT_HASHES_PUBKEY,
  SystemProgram,
  Transaction,
  VersionedTransaction,
  sendAndConfirmTransaction,
} from "@solana/web3.js";
import { TOKEN_PROGRAM_ID, createMint, getAccount, getOrCreateAssociatedTokenAccount, mintTo } from "@solana/spl-token";

const aqui = path.dirname(fileURLToPath(import.meta.url));
const RPC_URL = process.env.RPC_URL ?? "https://api.devnet.solana.com";
const WALLET = process.env.WALLET ?? path.join(os.homedir(), ".config/solana/id.json");
const PAUSA = Number(process.env.PAUSA ?? 2500);
const UNO = 1_000_000n;

if (!RPC_URL.includes("devnet")) throw new Error("Esta prueba solo corre en Devnet");

const idl = JSON.parse(fs.readFileSync(path.join(aqui, "../idl/pasanaku.json"), "utf8"));
const connection = new Connection(RPC_URL, "confirmed");
const pagador = Keypair.fromSecretKey(Uint8Array.from(JSON.parse(fs.readFileSync(WALLET, "utf8"))));
const programId = new PublicKey(idl.address);

const dormir = (ms) => new Promise((r) => setTimeout(r, ms));
const enlace = (firma) => `https://explorer.solana.com/tx/${firma}?cluster=devnet`;
function verificar(cond, msg) {
  if (!cond) throw new Error("FALLÓ: " + msg);
  console.log("  ✔", msg);
}

function walletDe(kp) {
  const firmar = (tx) => {
    if (tx instanceof VersionedTransaction) tx.sign([kp]);
    else tx.partialSign(kp);
    return tx;
  };
  return { publicKey: kp.publicKey, payer: kp, signTransaction: async (tx) => firmar(tx), signAllTransactions: async (txs) => txs.map(firmar) };
}
const programaPara = (kp) => new Program(idl, new AnchorProvider(connection, walletDe(kp), { commitment: "confirmed" }));
const pdaGrupo = (creador, id) =>
  PublicKey.findProgramAddressSync([Buffer.from("grupo"), creador.toBuffer(), new BN(id).toArrayLike(Buffer, "le", 8)], programId)[0];
const pdaBoveda = (grupo) => PublicKey.findProgramAddressSync([Buffer.from("boveda"), grupo.toBuffer()], programId)[0];
const saldo = async (cuenta) => (await getAccount(connection, cuenta)).amount;

// Lo mismo que state::mezclar y state::sortear_turnos en el programa: cualquiera puede repetir el sorteo.
const M64 = (1n << 64n) - 1n;
function mezclar(z) {
  z = ((z ^ (z >> 30n)) * 0xbf58476d1ce4e5b9n) & M64;
  z = ((z ^ (z >> 27n)) * 0x94d049bb133111ebn) & M64;
  return z ^ (z >> 31n);
}
function sortearTurnos(semilla, n) {
  const t = [...Array(n).keys()];
  for (let i = n - 1, paso = 0; i >= 1; i--, paso++) {
    const k = (paso % 4) * 8;
    const trozo = Buffer.from(semilla.slice(k, k + 8)).readBigUInt64LE(0);
    // Grupos de hasta 5: cada trozo tal cual. Desde el quinto paso se mezcla con el número de paso.
    const azar = paso < 4 ? trozo : mezclar(trozo ^ ((BigInt(paso) * 0x9e3779b97f4a7c15n) & M64));
    const j = Number(azar % BigInt(i + 1));
    [t[i], t[j]] = [t[j], t[i]];
  }
  return t;
}

// Lee la sysvar SlotHashes de la red: [(slot, hash)] del más nuevo al más viejo.
async function leerSlotHashes() {
  const info = await connection.getAccountInfo(SYSVAR_SLOT_HASHES_PUBKEY);
  const d = info.data;
  const n = Number(d.readBigUInt64LE(0));
  return Array.from({ length: n }, (_, k) => ({ slot: d.readBigUInt64LE(8 + k * 40), hash: d.subarray(16 + k * 40, 48 + k * 40) }));
}

async function main() {
  console.log("Programa:", programId.toBase58());

  // 1. Token de prueba y tres personas.
  const mint = await createMint(connection, pagador, pagador.publicKey, null, 6);
  console.log("Token de prueba:", mint.toBase58());
  const p = {};
  for (const nombre of ["Ana", "Carlos", "Beto"]) {
    const kp = Keypair.generate();
    await sendAndConfirmTransaction(
      connection,
      new Transaction().add(SystemProgram.transfer({ fromPubkey: pagador.publicKey, toPubkey: kp.publicKey, lamports: 0.01 * LAMPORTS_PER_SOL })),
      [pagador],
    );
    const ata = await getOrCreateAssociatedTokenAccount(connection, pagador, mint, kp.publicKey);
    await mintTo(connection, pagador, mint, ata.address, pagador, 10n * UNO);
    p[nombre] = { nombre, kp, cuenta: ata.address, prog: programaPara(kp) };
    await dormir(PAUSA);
  }
  const { Ana: ana, Carlos: carlos, Beto: beto } = p;

  // 2. Ana crea un grupo de 3 en modo Sorteo (aporte 1). Todos dejan (n−1) × aporte = 2 de garantía.
  const id = Date.now();
  const grupo = pdaGrupo(ana.kp.publicKey, id);
  const boveda = pdaBoveda(grupo);
  const base = { grupo, mint, boveda, tokenProgram: TOKEN_PROGRAM_ID };
  const enviar = async (promesa) => {
    const firma = await promesa;
    await dormir(PAUSA);
    return firma;
  };
  console.log(
    "\ncrear_grupo:",
    enlace(await enviar(ana.prog.methods.crearGrupo(new BN(id), new BN(UNO.toString()), 3, new BN(60), { sorteo: {} }, 0)
      .accountsPartial({ creador: ana.kp.publicKey, ...base, systemProgram: SystemProgram.programId }).rpc())),
  );
  console.log("Grupo:", grupo.toBase58());
  const unirse = (x) =>
    enviar(x.prog.methods.unirse(x.nombre, null).accountsPartial({ miembro: x.kp.publicKey, ...base, cuentaMiembro: x.cuenta }).rpc());
  const conCuenta = (x) => ({ miembro: x.kp.publicKey, ...base, cuentaMiembro: x.cuenta });

  console.log("unirse Ana:   ", enlace(await unirse(ana)));
  console.log("unirse Beto:  ", enlace(await unirse(beto)));
  verificar((await saldo(beto.cuenta)) === 8n * UNO, "Beto dejó 2 de garantía");
  console.log("salir Beto:   ", enlace(await enviar(beto.prog.methods.salir().accountsPartial(conCuenta(beto)).rpc())));
  verificar((await saldo(beto.cuenta)) === 10n * UNO, "Beto se salió y recuperó su garantía");
  console.log("unirse Beto:  ", enlace(await unirse(beto)));
  console.log("unirse Carlos:", enlace(await unirse(carlos)));

  let g = await ana.prog.account.grupo.fetch(grupo);
  verificar("sorteando" in g.estado, "el grupo está lleno y espera el sorteo");
  verificar((await saldo(boveda)) === 6n * UNO, "la bóveda tiene 6 de garantía (2 por cabeza)");
  const objetivo = BigInt(g.slotObjetivo.toString());
  console.log("  slot del sorteo:", objetivo.toString());

  // 3. Sortear cuando pase el slot objetivo.
  let firma;
  for (;;) {
    const slot = BigInt(await connection.getSlot("confirmed"));
    if (slot > objetivo + 1n) {
      try {
        firma = await beto.prog.methods.sortear().accountsPartial({ llamador: beto.kp.publicKey, grupo, slotHashes: SYSVAR_SLOT_HASHES_PUBKEY }).rpc();
        break;
      } catch (e) {
        if (!String(e).includes("SorteoTemprano")) throw e;
      }
    }
    await dormir(PAUSA);
  }
  console.log("sortear:", enlace(firma));
  await dormir(PAUSA);
  g = await ana.prog.account.grupo.fetch(grupo);
  verificar("activo" in g.estado, "sorteo hecho: el grupo arrancó");
  const sorteoSlot = BigInt(g.sorteoSlot.toString());
  const hash = Buffer.from(g.sorteoHash);
  verificar(sorteoSlot >= objetivo, `se usó el slot ${sorteoSlot} (objetivo ${objetivo})`);

  // Verificación pública: el hash es el de la red y es el primer slot desde el objetivo.
  const ventana = await leerSlotHashes();
  const entrada = ventana.find((e) => e.slot === sorteoSlot);
  verificar(entrada && Buffer.compare(entrada.hash, hash) === 0, "el hash guardado es el hash real de ese slot en la red");
  verificar(!ventana.some((e) => e.slot >= objetivo && e.slot < sorteoSlot), "no había un slot anterior válido: nadie eligió el slot");
  const semilla = Buffer.from(hash);
  grupo.toBuffer().forEach((b, i) => (semilla[i] ^= b));
  const turnos = g.miembros.map((m) => m.turno);
  verificar(JSON.stringify(turnos) === JSON.stringify(sortearTurnos(semilla, 3)), `turnos verificados: ${g.miembros.map((m) => `${m.nombre}=${m.turno + 1}`).join(", ")}`);

  // 4. Tres rondas: todos pagan; el que cobra paga último y recibe el pozo en la misma transacción.
  const porTurno = (t) => [ana, beto, carlos].find((x) => x.nombre === g.miembros.find((m) => m.turno === t).nombre);
  for (let ronda = 0; ronda < 3; ronda++) {
    const cobra = porTurno(ronda);
    const antes = await saldo(cobra.cuenta);
    for (const x of [ana, beto, carlos].filter((x) => x !== cobra).concat([cobra])) {
      await enviar(x.prog.methods.aportar(ronda).accountsPartial({ ...conCuenta(x), cuentaBeneficiario: cobra.cuenta }).rpc());
    }
    verificar((await saldo(cobra.cuenta)) === antes - UNO + 3n * UNO, `ronda ${ronda + 1}: ${cobra.nombre} cobró 3`);
  }
  g = await ana.prog.account.grupo.fetch(grupo);
  verificar("terminado" in g.estado, "el grupo terminó");

  // 5. Cada uno retira su garantía.
  for (const x of [ana, beto, carlos]) {
    console.log(`retirar ${x.nombre}:`, enlace(await enviar(x.prog.methods.retirarGarantia().accountsPartial(conCuenta(x)).rpc())));
    verificar((await saldo(x.cuenta)) === 10n * UNO, `${x.nombre} terminó con sus 10 (nadie perdió nada)`);
  }
  verificar((await saldo(boveda)) === 0n, "la bóveda quedó en cero");

  console.log("\nTODO OK en Devnet (sorteo). Grupo:", `https://explorer.solana.com/address/${grupo.toBase58()}?cluster=devnet`);
}

main().catch((e) => {
  console.error(e);
  if (e.logs) console.error(e.logs.join("\n"));
  process.exit(1);
});
