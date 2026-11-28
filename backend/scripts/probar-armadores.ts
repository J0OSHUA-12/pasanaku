// Prueba los armadores contra Devnet como lo haría la app: pide la transacción sin firmar,
// la firma con la wallet del usuario y la envía. Usa un token de prueba propio.
//
// Uso: npx tsx scripts/probar-armadores.ts   (WALLET = pagador con SOL de Devnet)

import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { Keypair, LAMPORTS_PER_SOL, SystemProgram, Transaction, sendAndConfirmTransaction } from "@solana/web3.js";
import { createMint, getOrCreateAssociatedTokenAccount, mintTo } from "@solana/spl-token";
import {
  armarAportar,
  armarCrear,
  armarCubrir,
  armarUnirse,
  conexion,
  leerGrupo,
  ErrorPasanaku,
  type TxArmada,
} from "../lib/pasanaku/index.js";

const WALLET = process.env.WALLET ?? path.join(os.homedir(), ".config/solana/id.json");
const pagador = Keypair.fromSecretKey(Uint8Array.from(JSON.parse(fs.readFileSync(WALLET, "utf8"))));
const conn = conexion();
const dormir = (ms: number) => new Promise((r) => setTimeout(r, ms));
// El RPC público de Devnet corta con 429 si mandamos muy seguido: pausa después de cada transacción.
const PAUSA = Number(process.env.PAUSA ?? 2500);

function verificar(cond: boolean, msg: string) {
  if (!cond) throw new Error("FALLÓ: " + msg);
  console.log("  ✔", msg);
}

// Lo que hará la app: deserializar, firmar con la wallet y enviar.
async function firmarYEnviar(armada: TxArmada, kp: Keypair): Promise<string> {
  const tx = Transaction.from(Buffer.from(armada.transaccion, "base64"));
  tx.partialSign(kp);
  const firma = await conn.sendRawTransaction(tx.serialize());
  await conn.confirmTransaction(firma, "confirmed");
  await dormir(PAUSA);
  return firma;
}

async function esperaError(p: Promise<unknown>, codigo: string) {
  try {
    await p;
  } catch (e) {
    if (e instanceof ErrorPasanaku && e.codigo === codigo) return console.log("  ✔ error esperado:", codigo, "-", e.message);
    throw e;
  }
  throw new Error("FALLÓ: se esperaba el error " + codigo);
}

async function main() {
  const mint = await createMint(conn, pagador, pagador.publicKey, null, 6);
  console.log("Token de prueba:", mint.toBase58());
  const gente: Record<string, Keypair> = {};
  for (const nombre of ["Ana", "Carlos", "Beto"]) {
    const kp = Keypair.generate();
    await sendAndConfirmTransaction(
      conn,
      new Transaction().add(SystemProgram.transfer({ fromPubkey: pagador.publicKey, toPubkey: kp.publicKey, lamports: 0.01 * LAMPORTS_PER_SOL })),
      [pagador],
    );
    const ata = await getOrCreateAssociatedTokenAccount(conn, pagador, mint, kp.publicKey);
    await mintTo(conn, pagador, mint, ata.address, pagador, 10_000_000n);
    gente[nombre] = kp;
    await dormir(PAUSA);
  }
  const { Ana: ana, Carlos: carlos, Beto: beto } = gente;
  const w = (kp: Keypair) => kp.publicKey.toBase58();

  // Ana crea el grupo y se une en la misma transacción (turno 3, contado desde 0 es el 2).
  const creado = await armarCrear({ wallet: w(ana), mint: mint.toBase58(), aporte: 1, maxMiembros: 3, duracionRonda: 45, nombre: "Ana", turno: 2 });
  console.log(creado.mensaje);
  await firmarYEnviar(creado, ana);
  const grupo = creado.grupo;
  console.log("Grupo:", grupo);

  await esperaError(armarUnirse({ wallet: w(carlos), grupo, nombre: "Carlos", turno: 2 }), "turno_ocupado");
  await firmarYEnviar(await armarUnirse({ wallet: w(carlos), grupo, nombre: "Carlos", turno: 0 }), carlos);
  await firmarYEnviar(await armarUnirse({ wallet: w(beto), grupo, nombre: "Beto", turno: 1 }), beto);

  let g = await leerGrupo(grupo);
  verificar(g.estado === "activo", "grupo activo");
  verificar(g.beneficiario?.nombre === "Carlos", "en la ronda 0 cobra Carlos");
  verificar(g.garantiaPorTurno.join(",") === "2,1,2", "garantía por turno 2, 1, 2");
  verificar(g.saldoBoveda === 5, "bóveda con 5 pUSDC");

  // Ronda 0: todos aportan.
  for (const kp of [beto, ana, carlos]) {
    const a = await armarAportar({ wallet: w(kp), grupo });
    console.log(" ", a.mensaje);
    await firmarYEnviar(a, kp);
  }
  g = await leerGrupo(grupo);
  verificar(g.rondaActual === 1 && g.beneficiario?.nombre === "Beto", "ronda 1, cobra Beto");
  verificar(g.miembros.find((m) => m.nombre === "Carlos")?.cobrado === true, "Carlos ya cobró");

  // Ronda 1: Carlos no paga. Antes de vencer no se puede cubrir.
  await firmarYEnviar(await armarAportar({ wallet: w(ana), grupo }), ana);
  await firmarYEnviar(await armarAportar({ wallet: w(beto), grupo }), beto);
  await esperaError(armarAportar({ wallet: w(beto), grupo }), "ya_pagaste");
  await esperaError(armarCubrir({ wallet: w(beto), grupo }), "ronda_no_vencida");
  g = await leerGrupo(grupo);
  verificar(g.faltanPagar.join(",") === "Carlos", "solo falta Carlos");
  // segundosRestantes usa la hora de la cadena; se repite hasta que la cadena diga que venció.
  while ((g = await leerGrupo(grupo)).segundosRestantes > 0) await dormir((g.segundosRestantes + 2) * 1000);
  await dormir(PAUSA);
  const cubrir = await armarCubrir({ wallet: w(beto), grupo });
  console.log(" ", cubrir.mensaje);
  await firmarYEnviar(cubrir, beto);
  g = await leerGrupo(grupo);
  const c = g.miembros.find((m) => m.nombre === "Carlos")!;
  verificar(c.garantia === 1 && c.vecesMoroso === 1, "la garantía de Carlos cubrió su aporte");
  verificar(g.rondaActual === 2, "ronda 2");
  console.log("\nTODO OK. Grupo:", `https://explorer.solana.com/address/${grupo}?cluster=devnet`);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
