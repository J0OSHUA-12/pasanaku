import { describe, expect, it } from "vitest";
import { Keypair, SystemProgram, Transaction, TransactionInstruction } from "@solana/web3.js";
import { mensajeDelPrograma, validarTransaccion } from "../api/enviar.js";
import { ErrorPasanaku, PROGRAM_ID } from "../lib/pasanaku/index.js";

const BLOCKHASH = Keypair.generate().publicKey.toBase58();

function tx(programa = PROGRAM_ID, firmar = true): string {
  const kp = Keypair.generate();
  const t = new Transaction({ feePayer: kp.publicKey, recentBlockhash: BLOCKHASH });
  t.add(
    programa.equals(SystemProgram.programId)
      ? SystemProgram.transfer({ fromPubkey: kp.publicKey, toPubkey: Keypair.generate().publicKey, lamports: 1 })
      : new TransactionInstruction({ programId: programa, keys: [{ pubkey: kp.publicKey, isSigner: true, isWritable: true }], data: Buffer.alloc(8) }),
  );
  if (firmar) t.sign(kp);
  return t.serialize({ requireAllSignatures: false }).toString("base64");
}

function codigo(f: () => unknown): string {
  try {
    f();
  } catch (e) {
    return e instanceof ErrorPasanaku ? e.codigo : "otro";
  }
  return "sin_error";
}

describe("validarTransaccion", () => {
  it("acepta una transacción firmada del programa Pasanaku", () => {
    expect(validarTransaccion(tx()).instructions[0].programId.equals(PROGRAM_ID)).toBe(true);
  });
  it("rechaza lo que no es base64 de una transacción", () => {
    expect(codigo(() => validarTransaccion(undefined))).toBe("transaccion_invalida");
    expect(codigo(() => validarTransaccion("hola"))).toBe("transaccion_invalida");
  });
  it("rechaza transacciones de otros programas", () => {
    expect(codigo(() => validarTransaccion(tx(SystemProgram.programId)))).toBe("transaccion_ajena");
  });
  it("rechaza transacciones sin la firma de la wallet", () => {
    expect(codigo(() => validarTransaccion(tx(PROGRAM_ID, false)))).toBe("sin_firma");
  });
});

describe("mensajeDelPrograma", () => {
  it("saca el mensaje de error de Anchor", () => {
    const logs = ["Program log: AnchorError occurred. Error Code: RondaNoVencida. Error Number: 6010. Error Message: La ronda todavía no venció."];
    expect(mensajeDelPrograma(logs)).toBe("La ronda todavía no venció");
  });
  it("devuelve null si no hay error del programa", () => {
    expect(mensajeDelPrograma(["Program log: hola"])).toBeNull();
    expect(mensajeDelPrograma(null)).toBeNull();
  });
});
