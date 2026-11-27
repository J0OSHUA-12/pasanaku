// POST /api/faucet  { wallet }  →  { firma, pusdc: 10, sol: 0.05 }
// Regala pUSDC y un poco de SOL de prueba para comisiones. SOLO DEVNET: con otro RPC se niega.
// La tesorera firma y paga; si el usuario no tiene su cuenta de tokens, se la crea en la misma transacción.

import type { VercelRequest, VercelResponse } from "@vercel/node";
import { Keypair, LAMPORTS_PER_SOL, PublicKey, SystemProgram, Transaction, sendAndConfirmTransaction } from "@solana/web3.js";
import {
  createAssociatedTokenAccountIdempotentInstruction,
  createMintToCheckedInstruction,
  getAssociatedTokenAddressSync,
} from "@solana/spl-token";
import { ErrorPasanaku, aJson, conexion, parsearDireccion, RPC_URL } from "../lib/pasanaku/index.js";

const PUSDC = 10;
const SOL = 0.05;
const UNA_HORA = 60 * 60 * 1000;
// Límite en memoria: una vez por hora por wallet (se reinicia con cada instancia; alcanza para la demo).
const ultimaVez = new Map<string, number>();

function tesoreria(): Keypair {
  const secreto = process.env.FAUCET_SECRET;
  if (!secreto) throw new ErrorPasanaku("faucet_no_configurado", "El faucet no está configurado", 503);
  return Keypair.fromSecretKey(Uint8Array.from(JSON.parse(secreto)));
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  try {
    if (req.method !== "POST") throw new ErrorPasanaku("metodo_no_permitido", "Usa POST", 405);
    if (!RPC_URL.includes("devnet")) throw new ErrorPasanaku("solo_devnet", "El faucet solo funciona en Devnet", 403);
    const body = typeof req.body === "string" ? JSON.parse(req.body) : (req.body ?? {});
    const wallet = parsearDireccion(body.wallet, "wallet");
    const clave = wallet.toBase58();
    const antes = ultimaVez.get(clave);
    if (antes && Date.now() - antes < UNA_HORA) {
      const min = Math.ceil((UNA_HORA - (Date.now() - antes)) / 60000);
      throw new ErrorPasanaku("ya_pediste", `Ya pediste hace poco. Vuelve a intentar en ${min} minutos.`, 429);
    }
    const mint = new PublicKey(process.env.MINT ?? "");
    const t = tesoreria();
    const ata = getAssociatedTokenAddressSync(mint, wallet);
    const tx = new Transaction().add(
      SystemProgram.transfer({ fromPubkey: t.publicKey, toPubkey: wallet, lamports: Math.round(SOL * LAMPORTS_PER_SOL) }),
      createAssociatedTokenAccountIdempotentInstruction(t.publicKey, ata, wallet, mint),
      createMintToCheckedInstruction(mint, ata, t.publicKey, BigInt(PUSDC * 1_000_000), 6),
    );
    ultimaVez.set(clave, Date.now());
    const firma = await sendAndConfirmTransaction(conexion(), tx, [t], { commitment: "confirmed" }).catch((e) => {
      ultimaVez.delete(clave);
      throw e;
    });
    res.status(200).json({ firma, pusdc: PUSDC, sol: SOL });
  } catch (e) {
    const { estado, cuerpo } = aJson(e instanceof SyntaxError ? new ErrorPasanaku("json_invalido", "El cuerpo no es JSON válido") : e);
    res.status(estado).json(cuerpo);
  }
}
