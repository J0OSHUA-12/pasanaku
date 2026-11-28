// Vecinos de prueba: wallets desechables que se unen y aportan a un grupo real de Devnet,
// para probar la app en un solo dispositivo (la tablet hace de una persona y estos de las demás).
//
// Uso (desde backend/, con MINT y TESORERIA_PATH o FAUCET_SECRET):
//   npx tsx scripts/vecinos.ts unirse  <grupo> [cuántos=2]
//   npx tsx scripts/vecinos.ts aportar <grupo>
//   npx tsx scripts/vecinos.ts estado  <grupo>
// Las llaves de los vecinos se guardan fuera del repo, en la carpeta temporal del sistema.

import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { Keypair, Transaction } from "@solana/web3.js";

process.env.FAUCET_SECRET ??= fs.readFileSync(process.env.TESORERIA_PATH ?? "", "utf8");
const { default: faucet } = await import("../api/faucet.js");
const { armarAportar, armarUnirse, conexion, leerGrupo } = await import("../lib/pasanaku/index.js");

const [accion, grupo, cuantos = "2"] = process.argv.slice(2);
if (!accion || !grupo) throw new Error("Uso: vecinos.ts <unirse|aportar|estado> <grupo> [cuántos]");
const archivo = path.join(os.tmpdir(), `pasanaku-vecinos-${grupo}.json`);
const NOMBRES = ["Ana", "Carlos", "Beto", "Rosa", "Luis", "Marta", "Jorge", "Elena", "Pedro"];
const dormir = (ms: number) => new Promise((r) => setTimeout(r, ms));

function cargar(): { nombre: string; kp: Keypair }[] {
  if (!fs.existsSync(archivo)) return [];
  return JSON.parse(fs.readFileSync(archivo, "utf8")).map((v: { nombre: string; secreto: number[] }) => ({
    nombre: v.nombre,
    kp: Keypair.fromSecretKey(Uint8Array.from(v.secreto)),
  }));
}

function pedirFaucet(wallet: string): Promise<{ estado: number; json: any }> {
  return new Promise((resolve) => {
    const res: any = { status: (estado: number) => ({ json: (json: unknown) => resolve({ estado, json }) }) };
    faucet({ method: "POST", body: { wallet } } as any, res);
  });
}

async function firmarYEnviar(transaccion: string, kp: Keypair) {
  const tx = Transaction.from(Buffer.from(transaccion, "base64"));
  tx.partialSign(kp);
  const firma = await conexion().sendRawTransaction(tx.serialize());
  await conexion().confirmTransaction(firma, "confirmed");
  await dormir(2500);
  return firma;
}

async function estado() {
  const g = await leerGrupo(grupo);
  console.log(`Estado: ${g.estado} · ronda ${g.rondaActual} · ${g.miembros.length}/${g.maxMiembros} · faltan pagar: ${g.faltanPagar.length}`);
  for (const m of g.miembros) console.log(`  - ${m.nombre} turno=${m.turno ?? "?"} pagado=${m.pagado} cobrado=${m.cobrado} garantía=${m.garantia}`);
  return g;
}

if (accion === "unirse") {
  const vecinos = cargar();
  const hasta = Math.min(vecinos.length + Number(cuantos), NOMBRES.length);
  for (let i = vecinos.length; i < hasta; i++) {
    const v = { nombre: NOMBRES[i], kp: Keypair.generate() };
    const f = await pedirFaucet(v.kp.publicKey.toBase58());
    if (f.estado !== 200) throw new Error(`Faucet falló para ${v.nombre}: ${JSON.stringify(f.json)}`);
    await dormir(2500);
    const armada = await armarUnirse({ wallet: v.kp.publicKey.toBase58(), grupo, nombre: v.nombre });
    console.log(`${v.nombre} se une:`, await firmarYEnviar(armada.transaccion, v.kp));
    vecinos.push(v);
    fs.writeFileSync(archivo, JSON.stringify(vecinos.map((x) => ({ nombre: x.nombre, secreto: Array.from(x.kp.secretKey) }))));
  }
  await estado();
} else if (accion === "aportar") {
  const g = await leerGrupo(grupo);
  for (const v of cargar()) {
    const yo = g.miembros.find((m) => m.wallet === v.kp.publicKey.toBase58());
    if (!yo || yo.pagado || g.estado !== "activo") continue;
    const armada = await armarAportar({ wallet: v.kp.publicKey.toBase58(), grupo });
    console.log(`${v.nombre} aporta:`, await firmarYEnviar(armada.transaccion, v.kp));
  }
  await estado();
} else {
  await estado();
}
