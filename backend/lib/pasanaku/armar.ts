// Armadores de transacciones SIN FIRMAR. La app (o el Blink) las firma con la wallet del usuario.
// Antes de armar, se validan las reglas del programa para dar errores claros en español.

import anchor from "@anchor-lang/core";

// @anchor-lang/core es CommonJS: en ESM (Node y Vercel) BN solo llega por el export por defecto.
const { BN } = anchor;
import { PublicKey, SystemProgram, Transaction, TransactionInstruction } from "@solana/web3.js";
import { TOKEN_PROGRAM_ID, getAccount, getAssociatedTokenAddressSync } from "@solana/spl-token";
import { ErrorPasanaku } from "./errores.js";
import { horaCadena, leerGrupoCrudo } from "./leer.js";
import {
  UNIDAD,
  aTokens,
  conexion,
  garantiaTurno,
  parsearDireccion,
  pdaBoveda,
  pdaGrupo,
  programa,
} from "./programa.js";

export interface TxArmada {
  /** Transacción serializada en base64, sin firmas. La paga y firma `wallet`. */
  transaccion: string;
  mensaje: string;
}

async function serializar(ixs: TransactionInstruction[], pagador: PublicKey): Promise<string> {
  const { blockhash } = await conexion().getLatestBlockhash("confirmed");
  const tx = new Transaction({ feePayer: pagador, recentBlockhash: blockhash }).add(...ixs);
  return tx.serialize({ requireAllSignatures: false, verifySignatures: false }).toString("base64");
}

async function saldoTokens(mint: PublicKey, dueno: PublicKey): Promise<bigint> {
  const ata = getAssociatedTokenAddressSync(mint, dueno);
  return getAccount(conexion(), ata)
    .then((c) => c.amount)
    .catch(() => 0n);
}

function exigirSaldo(saldo: bigint, necesario: bigint, para: string) {
  if (saldo < necesario) {
    throw new ErrorPasanaku(
      "saldo_insuficiente",
      `Necesitas ${aTokens(necesario)} pUSDC para ${para} y tienes ${aTokens(saldo)}. Pide más en el faucet.`,
    );
  }
}

function validarNombre(nombre: unknown): string {
  if (typeof nombre !== "string") throw new ErrorPasanaku("nombre_invalido", "Falta el nombre");
  const limpio = nombre.trim();
  if (limpio.length === 0 || Buffer.byteLength(limpio, "utf8") > 20) {
    throw new ErrorPasanaku("nombre_invalido", "El nombre debe tener entre 1 y 20 caracteres");
  }
  return limpio;
}

function entero(valor: unknown, campo: string, min: number, max: number): number {
  const n = typeof valor === "string" ? Number(valor) : valor;
  if (typeof n !== "number" || !Number.isInteger(n) || n < min || n > max) {
    throw new ErrorPasanaku("parametros_invalidos", `${campo} debe ser un entero entre ${min} y ${max}`);
  }
  return n;
}

async function ixUnirse(grupo: PublicKey, mint: PublicKey, miembro: PublicKey, nombre: string, turno: number) {
  return programa()
    .methods.unirse(nombre, turno)
    .accountsPartial({
      miembro,
      grupo,
      mint,
      boveda: pdaBoveda(grupo),
      cuentaMiembro: getAssociatedTokenAddressSync(mint, miembro),
      tokenProgram: TOKEN_PROGRAM_ID,
    })
    .instruction();
}

/**
 * Crea un grupo. Si viene `nombre` y `turno`, el creador también se une en la misma transacción
 * (una sola firma).
 */
export async function armarCrear(body: Record<string, unknown>): Promise<TxArmada & { grupo: string; id: string }> {
  const creador = parsearDireccion(body.wallet, "wallet");
  const mintTexto = body.mint ?? process.env.MINT;
  const mint = parsearDireccion(mintTexto, "mint");
  const aporteTokens = typeof body.aporte === "string" ? Number(body.aporte) : body.aporte;
  if (typeof aporteTokens !== "number" || !(aporteTokens > 0) || aporteTokens > 1_000_000) {
    throw new ErrorPasanaku("parametros_invalidos", "El aporte debe ser mayor que cero");
  }
  const aporte = BigInt(Math.round(aporteTokens * UNIDAD));
  const maxMiembros = entero(body.maxMiembros, "maxMiembros", 2, 5);
  const duracion = entero(body.duracionRonda ?? 120, "duracionRonda", 10, 31 * 24 * 3600);

  const id = BigInt(Date.now());
  const grupo = pdaGrupo(creador, id);
  const ixs: TransactionInstruction[] = [
    await programa()
      .methods.crearGrupo(new BN(id.toString()), new BN(aporte.toString()), maxMiembros, new BN(duracion), {
        turnoElegido: {},
      })
      .accountsPartial({
        creador,
        grupo,
        mint,
        boveda: pdaBoveda(grupo),
        tokenProgram: TOKEN_PROGRAM_ID,
        systemProgram: SystemProgram.programId,
      })
      .instruction(),
  ];

  let mensaje = `Creas un pasanaku de ${maxMiembros} personas con aporte de ${aporteTokens} pUSDC por ronda.`;
  if (body.nombre !== undefined || body.turno !== undefined) {
    const nombre = validarNombre(body.nombre);
    const turno = entero(body.turno, "turno", 0, maxMiembros - 1);
    const garantia = garantiaTurno(turno, maxMiembros, aporte, "turnoElegido");
    exigirSaldo(await saldoTokens(mint, creador), garantia, "la garantía");
    ixs.push(await ixUnirse(grupo, mint, creador, nombre, turno));
    mensaje += ` Te unes con el turno ${turno + 1} y dejas ${aTokens(garantia)} pUSDC de garantía en la bóveda del grupo.`;
  }
  return { transaccion: await serializar(ixs, creador), grupo: grupo.toBase58(), id: id.toString(), mensaje };
}

export async function armarUnirse(body: Record<string, unknown>): Promise<TxArmada> {
  const miembro = parsearDireccion(body.wallet, "wallet");
  const grupo = parsearDireccion(body.grupo, "grupo");
  const nombre = validarNombre(body.nombre);
  const g = await leerGrupoCrudo(grupo);
  if (g.estado !== "abierto") throw new ErrorPasanaku("grupo_no_abierto", "El grupo ya no acepta miembros");
  if (g.miembros.some((m) => m.wallet.equals(miembro))) {
    throw new ErrorPasanaku("ya_es_miembro", "Ya eres miembro de este grupo");
  }
  const turno = entero(body.turno, "turno", 0, g.maxMiembros - 1);
  if (g.miembros.some((m) => m.turno === turno)) {
    throw new ErrorPasanaku("turno_ocupado", "Ese turno ya está ocupado");
  }
  const garantia = garantiaTurno(turno, g.maxMiembros, g.aporteU, g.modo);
  exigirSaldo(await saldoTokens(g.mint, miembro), garantia, "la garantía");
  const ix = await ixUnirse(grupo, g.mint, miembro, nombre, turno);
  return {
    transaccion: await serializar([ix], miembro),
    mensaje: `Te unes con el turno ${turno + 1}. Dejas ${aTokens(garantia)} pUSDC de garantía en la bóveda del grupo, que no controla ninguna persona.`,
  };
}

export async function armarAportar(body: Record<string, unknown>): Promise<TxArmada & { beneficiario: string }> {
  const miembro = parsearDireccion(body.wallet, "wallet");
  const grupo = parsearDireccion(body.grupo, "grupo");
  const g = await leerGrupoCrudo(grupo);
  if (g.estado !== "activo") throw new ErrorPasanaku("grupo_no_activo", "El grupo no está activo");
  const yo = g.miembros.find((m) => m.wallet.equals(miembro));
  if (!yo) throw new ErrorPasanaku("no_es_miembro", "No eres miembro de este grupo");
  if (yo.pagado) throw new ErrorPasanaku("ya_pagaste", "Ya pagaste esta ronda");
  const beneficiario = g.miembros.find((m) => m.turno === g.rondaActual);
  if (!beneficiario) throw new ErrorPasanaku("sin_beneficiario", "No se encontró a quién le toca cobrar", 500);
  exigirSaldo(await saldoTokens(g.mint, miembro), g.aporteU, "el aporte");

  const ix = await programa()
    .methods.aportar(g.rondaActual)
    .accountsPartial({
      miembro,
      grupo,
      mint: g.mint,
      boveda: pdaBoveda(grupo),
      cuentaMiembro: getAssociatedTokenAddressSync(g.mint, miembro),
      cuentaBeneficiario: getAssociatedTokenAddressSync(g.mint, beneficiario.wallet),
      tokenProgram: TOKEN_PROGRAM_ID,
    })
    .instruction();
  const faltan = g.miembros.filter((m) => !m.pagado).length;
  const pozo = aTokens(g.aporteU * BigInt(g.maxMiembros));
  return {
    transaccion: await serializar([ix], miembro),
    beneficiario: beneficiario.nombre,
    mensaje:
      `Aportas ${aTokens(g.aporteU)} pUSDC a la bóveda del grupo (controlada por el programa, no por una persona). ` +
      `El pozo de ${pozo} pUSDC lo cobra ${beneficiario.nombre}` +
      (faltan === 1 ? " en esta misma transacción, porque eres el último que falta." : "."),
  };
}

export async function armarCubrir(body: Record<string, unknown>): Promise<TxArmada> {
  const llamador = parsearDireccion(body.wallet, "wallet");
  const grupo = parsearDireccion(body.grupo, "grupo");
  const g = await leerGrupoCrudo(grupo);
  if (g.estado !== "activo") throw new ErrorPasanaku("grupo_no_activo", "El grupo no está activo");
  const restante = g.finRonda.toNumber() - (await horaCadena());
  if (restante > 0) {
    throw new ErrorPasanaku("ronda_no_vencida", `La ronda todavía no venció. Faltan ${restante} segundos.`);
  }
  const beneficiario = g.miembros.find((m) => m.turno === g.rondaActual);
  if (!beneficiario) throw new ErrorPasanaku("sin_beneficiario", "No se encontró a quién le toca cobrar", 500);
  const morosos = g.miembros.filter((m) => !m.pagado && m.turno !== g.rondaActual).map((m) => m.nombre);

  const ix = await programa()
    .methods.cubrirMoroso(g.rondaActual)
    .accountsPartial({
      llamador,
      grupo,
      mint: g.mint,
      boveda: pdaBoveda(grupo),
      cuentaBeneficiario: getAssociatedTokenAddressSync(g.mint, beneficiario.wallet),
      tokenProgram: TOKEN_PROGRAM_ID,
    })
    .instruction();
  return {
    transaccion: await serializar([ix], llamador),
    mensaje:
      (morosos.length ? `La garantía de ${morosos.join(", ")} cubre su aporte. ` : "") +
      `${beneficiario.nombre} recibe el pozo.`,
  };
}
