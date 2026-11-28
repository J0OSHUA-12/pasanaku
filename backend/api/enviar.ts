// POST /api/enviar  { transaccion: base64 ya firmada por la wallet }  →  { firma }
// La wallet solo firma (signTransactions) y este endpoint la manda a Solana y espera la confirmación.
// Así evitamos el cuelgue de Phantom con signAndSendTransactions cuando el cliente no manda minContextSlot.
// No firma nada: solo reenvía transacciones completas que usan el programa Pasanaku.

import type { VercelRequest, VercelResponse } from "@vercel/node";
import { ComputeBudgetProgram, SendTransactionError, Transaction } from "@solana/web3.js";
import { ErrorPasanaku, PROGRAM_ID, aJson, conexion } from "../lib/pasanaku/index.js";

const PROGRAMAS_PERMITIDOS = new Set([PROGRAM_ID.toBase58(), ComputeBudgetProgram.programId.toBase58()]);

// Saca el mensaje del programa de los logs de Anchor ("Error Message: ...").
export function mensajeDelPrograma(logs: string[] | null | undefined): string | null {
  for (const linea of logs ?? []) {
    const m = linea.match(/Error Message: (.+?)\.?$/);
    if (m) return m[1];
  }
  return null;
}

export function validarTransaccion(base64: unknown): Transaction {
  if (typeof base64 !== "string" || base64.length === 0 || base64.length > 2000) {
    throw new ErrorPasanaku("transaccion_invalida", "Falta la transacción firmada en base64");
  }
  let tx: Transaction;
  try {
    tx = Transaction.from(Buffer.from(base64, "base64"));
  } catch {
    throw new ErrorPasanaku("transaccion_invalida", "La transacción no se puede leer");
  }
  if (tx.instructions.length === 0 || tx.instructions.some((ix) => !PROGRAMAS_PERMITIDOS.has(ix.programId.toBase58()))) {
    throw new ErrorPasanaku("transaccion_ajena", "Solo se envían transacciones del programa Pasanaku", 403);
  }
  if (!tx.verifySignatures(true)) {
    throw new ErrorPasanaku("sin_firma", "La transacción no está firmada por la wallet");
  }
  return tx;
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  try {
    if (req.method !== "POST") throw new ErrorPasanaku("metodo_no_permitido", "Usa POST", 405);
    const body = typeof req.body === "string" ? JSON.parse(req.body) : (req.body ?? {});
    const tx = validarTransaccion(body.transaccion);
    const c = conexion();
    let firma = "";
    // En Devnet una transacción vence en ~40 s. Si el nodo dice "Blockhash not found", puede ser que
    // ese nodo esté atrasado: se reintenta una vez antes de dar la transacción por vencida.
    for (let intento = 0; !firma; intento++) {
      try {
        firma = await c.sendRawTransaction(tx.serialize(), { preflightCommitment: "confirmed", maxRetries: 3 });
      } catch (e) {
        if (!(e instanceof SendTransactionError)) throw e;
        const msg = mensajeDelPrograma(await e.getLogs(c).catch(() => null));
        if (msg) throw new ErrorPasanaku("programa_rechazo", msg);
        if (!/Blockhash not found|block height exceeded/i.test(e.message)) throw e;
        if (intento >= 1) throw new ErrorPasanaku("transaccion_vencida", "La transacción venció antes de enviarse. Fírmala otra vez.", 409);
        await new Promise((r) => setTimeout(r, 1500));
      }
    }
    const conf = await c.confirmTransaction(
      { signature: firma, blockhash: tx.recentBlockhash!, lastValidBlockHeight: (await c.getLatestBlockhash("confirmed")).lastValidBlockHeight },
      "confirmed",
    );
    if (conf.value.err) throw new ErrorPasanaku("transaccion_fallida", `La transacción falló: ${JSON.stringify(conf.value.err)}`);
    res.status(200).json({ firma });
  } catch (e) {
    const { estado, cuerpo } = aJson(e instanceof SyntaxError ? new ErrorPasanaku("json_invalido", "El cuerpo no es JSON válido") : e);
    res.status(estado).json(cuerpo);
  }
}
