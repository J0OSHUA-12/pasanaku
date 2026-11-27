// Prueba contra Devnet los armadores de la pieza 2 (modo sorteo, salir y retirar), como lo haría la app:
// pide la transacción sin firmar, la firma con la wallet del usuario y la envía.
//
// Uso: npx tsx scripts/probar-sorteo.ts   (WALLET = pagador con SOL de Devnet)

import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { Keypair, LAMPORTS_PER_SOL, SystemProgram, Transaction, sendAndConfirmTransaction } from "@solana/web3.js";
import { createMint, getOrCreateAssociatedTokenAccount, mintTo } from "@solana/spl-token";
import {
  armarAportar,
  armarCrear,
  armarRetirar,
  armarSalir,
  armarSortear,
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
// El RPC público de Devnet corta con 429 si mandamos muy seguido.
const PAUSA = Number(process.env.PAUSA ?? 2500);

function verificar(cond: boolean, msg: string) {
  if (!cond) throw new Error("FALLÓ: " + msg);
  console.log("  ✔", msg);
}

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
  const nombreDe = new Map([ana, carlos, beto].map((kp, i) => [w(kp), ["Ana", "Carlos", "Beto"][i]]));

  // Ana crea un grupo en modo sorteo y se une en la misma transacción (sin elegir turno).
  const creado = await armarCrear({ wallet: w(ana), mint: mint.toBase58(), aporte: 1, maxMiembros: 3, duracionRonda: 120, modo: "sorteo", nombre: "Ana" });
  console.log(creado.mensaje);
  await firmarYEnviar(creado, ana);
  const grupo = creado.grupo;
  console.log("Grupo:", grupo);

  // Beto entra y se arrepiente: sale y recupera su garantía.
  await firmarYEnviar(await armarUnirse({ wallet: w(beto), grupo, nombre: "Beto" }), beto);
  await esperaError(armarRetirar({ wallet: w(beto), grupo }), "grupo_no_terminado");
  const salir = await armarSalir({ wallet: w(beto), grupo });
  console.log(" ", salir.mensaje);
  await firmarYEnviar(salir, beto);
  let g = await leerGrupo(grupo);
  verificar(g.miembros.length === 1, "Beto salió del grupo");
  await esperaError(armarSalir({ wallet: w(beto), grupo }), "no_es_miembro");

  await esperaError(armarSortear({ wallet: w(ana), grupo }), "no_hay_sorteo");
  await firmarYEnviar(await armarUnirse({ wallet: w(beto), grupo, nombre: "Beto" }), beto);
  const ultimo = await armarUnirse({ wallet: w(carlos), grupo, nombre: "Carlos" });
  console.log(" ", ultimo.mensaje);
  await firmarYEnviar(ultimo, carlos);

  g = await leerGrupo(grupo);
  verificar(g.estado === "sorteando", "grupo lleno, esperando el sorteo");
  verificar(g.garantiaPorTurno.join(",") === "2,2,2", "en modo sorteo todos dejan 2 de garantía");
  verificar(g.sorteo !== null && g.sorteo.slot === null, `sorteo pendiente en el slot ${g.sorteo?.slotObjetivo}`);
  await esperaError(armarSalir({ wallet: w(ana), grupo }), "no_se_puede_salir");

  // Sortear: si todavía es temprano, el backend lo dice y se reintenta.
  for (;;) {
    try {
      const s = await armarSortear({ wallet: w(carlos), grupo });
      console.log(" ", s.mensaje);
      await firmarYEnviar(s, carlos);
      break;
    } catch (e) {
      if (!(e instanceof ErrorPasanaku && e.codigo === "sorteo_temprano")) throw e;
      console.log("  …", e.message);
      await dormir(PAUSA);
    }
  }
  g = await leerGrupo(grupo);
  verificar(g.estado === "activo", "turnos sorteados: " + g.miembros.map((m) => `${m.nombre}=${(m.turno ?? 0) + 1}`).join(", "));
  verificar(g.sorteo?.slot !== null && g.sorteo?.hash?.length === 64, `sorteo con el slot ${g.sorteo?.slot}`);

  // Tres rondas: pagan todos, el que cobra al final.
  const kps = [ana, carlos, beto];
  for (let ronda = 0; ronda < 3; ronda++) {
    g = await leerGrupo(grupo);
    const cobra = g.beneficiario!.wallet;
    for (const kp of kps.filter((k) => w(k) !== cobra).concat(kps.filter((k) => w(k) === cobra))) {
      await firmarYEnviar(await armarAportar({ wallet: w(kp), grupo }), kp);
    }
    console.log(`  ronda ${ronda + 1}: cobró ${nombreDe.get(cobra)}`);
  }
  g = await leerGrupo(grupo);
  verificar(g.estado === "terminado", "el grupo terminó");

  // Cada uno retira su garantía.
  for (const kp of kps) {
    const r = await armarRetirar({ wallet: w(kp), grupo });
    console.log(" ", nombreDe.get(w(kp)) + ":", r.mensaje);
    await firmarYEnviar(r, kp);
  }
  await esperaError(armarRetirar({ wallet: w(ana), grupo }), "garantia_ya_retirada");
  g = await leerGrupo(grupo);
  verificar(g.saldoBoveda === 0, "la bóveda quedó en cero");
  verificar(g.miembros.every((m) => m.garantiaRetirada), "todos retiraron su garantía");

  console.log("\nTODO OK (sorteo). Grupo:", `https://explorer.solana.com/address/${grupo}?cluster=devnet`);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
