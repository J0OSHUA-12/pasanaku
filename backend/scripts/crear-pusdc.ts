// Crea en Devnet el token de prueba pUSDC (6 decimales, programa Token clásico).
// La autoridad de mint es la wallet tesorera del faucet. Se corre UNA vez:
//   TESORERIA_PATH=/ruta/tesoreria.json npx tsx scripts/crear-pusdc.ts
// La clave de la tesorera vive fuera del repo; nunca se copia aquí.

import fs from "node:fs";
import { Connection, Keypair } from "@solana/web3.js";
import { createMint } from "@solana/spl-token";

const RPC_URL = process.env.RPC_URL ?? "https://api.devnet.solana.com";
if (!RPC_URL.includes("devnet")) throw new Error("pUSDC es solo para Devnet");
const ruta = process.env.TESORERIA_PATH ?? "C:\\Users\\Yeshua\\.pasanaku-secrets\\tesoreria.json";
const tesoreria = Keypair.fromSecretKey(Uint8Array.from(JSON.parse(fs.readFileSync(ruta, "utf8"))));

const conn = new Connection(RPC_URL, "confirmed");
const mint = await createMint(conn, tesoreria, tesoreria.publicKey, null, 6);
console.log("Tesorera:", tesoreria.publicKey.toBase58());
console.log(`MINT=${mint.toBase58()}`);
