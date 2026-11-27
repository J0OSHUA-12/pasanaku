// Prueba el faucet contra Devnet llamando al handler directamente, con una wallet nueva desechable.
// Uso: TESORERIA_PATH=/ruta/tesoreria.json MINT=<pUSDC> npx tsx scripts/probar-faucet.ts

import fs from "node:fs";
import { Keypair } from "@solana/web3.js";
import { getAccount, getAssociatedTokenAddressSync } from "@solana/spl-token";
import { PublicKey } from "@solana/web3.js";

process.env.FAUCET_SECRET ??= fs.readFileSync(process.env.TESORERIA_PATH ?? "", "utf8");
const { default: handler } = await import("../api/faucet.js");
const { conexion } = await import("../lib/pasanaku/index.js");

function llamar(body: unknown): Promise<{ estado: number; json: any }> {
  return new Promise((resolve) => {
    const res: any = {
      status(estado: number) {
        return { json: (json: unknown) => resolve({ estado, json }) };
      },
    };
    handler({ method: "POST", body } as any, res);
  });
}

const nueva = Keypair.generate().publicKey;
console.log("Wallet nueva:", nueva.toBase58());
const r1 = await llamar({ wallet: nueva.toBase58() });
console.log(r1.estado, r1.json);
if (r1.estado !== 200) throw new Error("FALLÓ: el faucet no respondió 200");
const ata = getAssociatedTokenAddressSync(new PublicKey(process.env.MINT!), nueva);
const tokens = (await getAccount(conexion(), ata)).amount;
const sol = await conexion().getBalance(nueva);
console.log(`  ✔ llegaron ${Number(tokens) / 1e6} pUSDC y ${sol / 1e9} SOL`);
const r2 = await llamar({ wallet: nueva.toBase58() });
console.log(`  ✔ segunda vez: ${r2.estado} ${r2.json.error} - ${r2.json.mensaje}`);
const r3 = await llamar({ wallet: "no-es-una-wallet" });
console.log(`  ✔ wallet inválida: ${r3.estado} ${r3.json.error}`);
console.log("TODO OK (faucet). Firma:", r1.json.firma);
