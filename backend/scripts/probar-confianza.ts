// Prueba contra Devnet la pieza 3: un grupo de 6 personas con sorteo y garantía de confianza (tope de 1 cuota),
// armado con los mismos endpoints que usa la app.
//
// Uso (desde backend/): MINT=<pUSDC> TESORERIA_PATH=/ruta/tesoreria.json npx tsx scripts/probar-confianza.ts

import fs from "node:fs";
import { Keypair, Transaction } from "@solana/web3.js";

process.env.FAUCET_SECRET ??= fs.readFileSync(process.env.TESORERIA_PATH ?? "", "utf8");
const { default: faucet } = await import("../api/faucet.js");
const { armarCrear, armarSortear, armarUnirse, conexion, leerGrupo, ErrorPasanaku } = await import("../lib/pasanaku/index.js");

const dormir = (ms: number) => new Promise((r) => setTimeout(r, ms));
function verificar(cond: boolean, msg: string) {
  if (!cond) throw new Error("FALLÓ: " + msg);
  console.log("  ✔", msg);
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

const nombres = ["Ana", "Carlos", "Beto", "Rosa", "Luis", "Marta"];
const gente = nombres.map((nombre) => ({ nombre, kp: Keypair.generate() }));
for (const p of gente) {
  const f = await pedirFaucet(p.kp.publicKey.toBase58());
  if (f.estado !== 200) throw new Error(`faucet ${p.nombre}: ${JSON.stringify(f.json)}`);
  await dormir(2500);
}
console.log("6 wallets con pUSDC y SOL de prueba");

// 1. Ana crea el grupo de 6 con sorteo y garantía de confianza de 1 cuota, y se une en la misma firma.
const creado = await armarCrear({
  wallet: gente[0].kp.publicKey.toBase58(), aporte: 1, maxMiembros: 6, duracionRonda: 60,
  modo: "sorteo", garantiaRondas: 1, nombre: "Ana",
});
console.log("crear:", await firmarYEnviar(creado.transaccion, gente[0].kp));
console.log("  ", creado.mensaje);
let g = await leerGrupo(creado.grupo);
verificar(g.maxMiembros === 6 && g.garantiaRondas === 1, "grupo de 6 con garantía de confianza de 1 cuota");
verificar(g.miembros[0].garantia === 1, "Ana deja 1 pUSDC de garantía (blindada habrían sido 5)");

// 2. Se unen los otros 5.
for (const p of gente.slice(1)) {
  const u = await armarUnirse({ wallet: p.kp.publicKey.toBase58(), grupo: creado.grupo, nombre: p.nombre });
  await firmarYEnviar(u.transaccion, p.kp);
}
g = await leerGrupo(creado.grupo);
verificar(g.estado === "sorteando" && g.miembros.length === 6, "6 de 6: el grupo espera el sorteo");
verificar(g.miembros.every((m) => m.garantia === 1), "todos dejaron 1 pUSDC");
verificar(g.saldoBoveda === 6, "en la bóveda hay 6 pUSDC");

// 3. Sorteo con 6 personas (usa la mezcla nueva desde el quinto paso).
for (let intento = 0; ; intento++) {
  try {
    const s = await armarSortear({ wallet: gente[2].kp.publicKey.toBase58(), grupo: creado.grupo });
    console.log("sortear:", await firmarYEnviar(s.transaccion, gente[2].kp));
    break;
  } catch (e) {
    if (e instanceof ErrorPasanaku && e.codigo === "sorteo_temprano" && intento < 10) { await dormir(3000); continue; }
    throw e;
  }
}
g = await leerGrupo(creado.grupo);
const turnos = g.miembros.map((m) => m.turno).sort((a, b) => (a ?? 0) - (b ?? 0));
verificar(g.estado === "activo", "sorteo hecho: ronda 1 activa");
verificar(JSON.stringify(turnos) === JSON.stringify([0, 1, 2, 3, 4, 5]), `turnos válidos: ${g.miembros.map((m) => `${m.nombre}=${(m.turno ?? 0) + 1}`).join(", ")}`);
verificar(g.beneficiario !== null && g.pozo === 6, `cobra primero ${g.beneficiario?.nombre}, pozo de 6 pUSDC`);
console.log("TODO OK (pieza 3). Grupo:", creado.grupo);
