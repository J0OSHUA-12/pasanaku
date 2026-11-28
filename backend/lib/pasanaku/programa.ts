// Conexión con el programa Pasanaku en Devnet. El backend solo lee y arma transacciones:
// nunca firma ni toca plata.

import { AnchorProvider, Program } from "@anchor-lang/core";
import { Connection, Keypair, PublicKey } from "@solana/web3.js";
import { IDL } from "../../idl/idl.js";
import type { Pasanaku } from "../../idl/pasanaku.js";
import { ErrorPasanaku } from "./errores.js";

export const PROGRAM_ID = new PublicKey(IDL.address);
export const RPC_URL = process.env.RPC_URL ?? "https://api.devnet.solana.com";
export const DECIMALES = 6;
export const UNIDAD = 10 ** DECIMALES;

let cache: { conexion: Connection; programa: Program<Pasanaku> } | undefined;

// Wallet de solo lectura: si alguien intentara firmar con ella, falla.
const walletLectura = {
  publicKey: Keypair.generate().publicKey,
  signTransaction: async () => {
    throw new Error("El backend no firma transacciones");
  },
  signAllTransactions: async () => {
    throw new Error("El backend no firma transacciones");
  },
};

export function conexion(): Connection {
  return cliente().conexion;
}

export function programa(): Program<Pasanaku> {
  return cliente().programa;
}

function cliente() {
  if (!cache) {
    const conexion = new Connection(RPC_URL, "confirmed");
    const provider = new AnchorProvider(conexion, walletLectura as never, { commitment: "confirmed" });
    cache = { conexion, programa: new Program<Pasanaku>(IDL, provider) };
  }
  return cache;
}

export function u64LE(n: bigint): Buffer {
  const b = Buffer.alloc(8);
  b.writeBigUInt64LE(n);
  return b;
}

/** Cuenta Grupo: semillas ["grupo", creador, id]. */
export function pdaGrupo(creador: PublicKey, id: bigint): PublicKey {
  return PublicKey.findProgramAddressSync([Buffer.from("grupo"), creador.toBuffer(), u64LE(id)], PROGRAM_ID)[0];
}

/** Bóveda de tokens del grupo: semillas ["boveda", grupo]. */
export function pdaBoveda(grupo: PublicKey): PublicKey {
  return PublicKey.findProgramAddressSync([Buffer.from("boveda"), grupo.toBuffer()], PROGRAM_ID)[0];
}

export function parsearDireccion(valor: unknown, campo: string): PublicKey {
  if (typeof valor !== "string" || valor.length < 32 || valor.length > 44) {
    throw new ErrorPasanaku("direccion_invalida", `El campo ${campo} no es una dirección de Solana válida`);
  }
  try {
    return new PublicKey(valor);
  } catch {
    throw new ErrorPasanaku("direccion_invalida", `El campo ${campo} no es una dirección de Solana válida`);
  }
}

/**
 * Garantía que deja quien entra con el turno i (contado desde 0): máx(i, n−1−i) × aporte
 * ((n−1) × aporte en modo sorteo). Con tope (garantiaRondas > 0), como mucho ese número de cuotas.
 * Es la misma cuenta que Grupo::garantia_requerida en el programa.
 */
export function garantiaTurno(
  turno: number,
  maxMiembros: number,
  aporte: bigint,
  modo: "turnoElegido" | "sorteo",
  garantiaRondas = 0,
): bigint {
  const completa = modo === "sorteo" ? maxMiembros - 1 : Math.max(turno, maxMiembros - 1 - turno);
  const veces = garantiaRondas > 0 ? Math.min(completa, garantiaRondas) : completa;
  return aporte * BigInt(veces);
}

export const aTokens = (unidades: bigint): number => Number(unidades) / UNIDAD;
