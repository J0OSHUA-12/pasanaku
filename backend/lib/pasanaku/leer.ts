// Lee la cuenta Grupo de la cadena y la devuelve en JSON legible para la app y el Blink.

import { PublicKey, SYSVAR_CLOCK_PUBKEY } from "@solana/web3.js";
import { getAccount } from "@solana/spl-token";
import { ErrorPasanaku } from "./errores.js";
import { aTokens, conexion, garantiaTurno, parsearDireccion, pdaBoveda, programa } from "./programa.js";

export type Estado = "abierto" | "sorteando" | "activo" | "terminado";
export type Modo = "turnoElegido" | "sorteo";

export interface MiembroJson {
  wallet: string;
  nombre: string;
  turno: number | null;
  garantia: number;
  deuda: number;
  pagado: boolean;
  cobrado: boolean;
  vecesMoroso: number;
  garantiaRetirada: boolean;
  /** Lo que todavía debe al grupo (en pUSDC): sus aportes de las rondas que faltan. Sobre todo importa si ya cobró. */
  debe: number;
}

/** Modo sorteo: con qué slot se sortea (y, si ya se hizo, con qué hash) para que cualquiera lo verifique. */
export interface SorteoJson {
  slotObjetivo: number;
  slot: number | null;
  hash: string | null;
}

export interface GrupoJson {
  direccion: string;
  creador: string;
  mint: string;
  boveda: string;
  aporte: number;
  pozo: number;
  maxMiembros: number;
  modo: Modo;
  estado: Estado;
  rondaActual: number;
  finRonda: number;
  segundosRestantes: number;
  duracionRonda: number;
  beneficiario: MiembroJson | null;
  miembros: MiembroJson[];
  faltanPagar: string[];
  turnosLibres: number[];
  garantiaPorTurno: number[];
  saldoBoveda: number;
  sorteo: SorteoJson | null;
  /** Tope de la garantía en cuotas: 0 = completa ("blindada"); k = "confianza". */
  garantiaRondas: number;
  /** Lo que las garantías no alcanzaron a cubrir (solo pasa con garantía de confianza). */
  faltante: number;
}

/**
 * Hora de la cadena (unix, en segundos): la misma que usa el programa para decidir si venció la ronda.
 * En Devnet puede ir varios segundos atrás del reloj real, así que no usamos Date.now().
 */
export async function horaCadena(): Promise<number> {
  const info = await conexion().getAccountInfo(SYSVAR_CLOCK_PUBKEY);
  if (!info) return Math.floor(Date.now() / 1000);
  // Clock: slot u64, epoch_start_timestamp i64, epoch u64, leader_schedule_epoch u64, unix_timestamp i64.
  return Number(info.data.readBigInt64LE(32));
}

/** Datos crudos del grupo, para los armadores de transacciones. */
export async function leerGrupoCrudo(grupo: PublicKey) {
  const g = await programa().account.grupo.fetchNullable(grupo);
  if (!g) throw new ErrorPasanaku("grupo_no_existe", "No existe un grupo con esa dirección", 404);
  const estado = Object.keys(g.estado)[0] as Estado;
  const modo = Object.keys(g.modo)[0] as Modo;
  return { ...g, estado, modo, aporteU: BigInt(g.aporte.toString()) };
}

export async function leerGrupo(direccion: unknown): Promise<GrupoJson> {
  const pk = parsearDireccion(direccion, "grupo");
  const g = await leerGrupoCrudo(pk);
  const boveda = pdaBoveda(pk);
  const saldoBoveda = await getAccount(conexion(), boveda)
    .then((c) => c.amount)
    .catch(() => 0n);

  const miembros: MiembroJson[] = g.miembros.map((m) => ({
    wallet: m.wallet.toBase58(),
    nombre: m.nombre,
    turno: m.turno === 255 ? null : m.turno,
    garantia: aTokens(BigInt(m.garantia.toString())),
    deuda: aTokens(BigInt(m.deuda.toString())),
    pagado: m.pagado,
    cobrado: m.cobrado,
    vecesMoroso: m.vecesMoroso,
    garantiaRetirada: m.garantiaRetirada,
    debe:
      g.estado === "activo"
        ? aTokens(g.aporteU * BigInt(Math.max(0, g.maxMiembros - g.rondaActual - (m.pagado ? 1 : 0))))
        : 0,
  }));
  const sorteoSlot = Number(g.sorteoSlot.toString());
  const sorteo: SorteoJson | null =
    g.modo === "sorteo"
      ? {
          slotObjetivo: Number(g.slotObjetivo.toString()),
          slot: sorteoSlot > 0 ? sorteoSlot : null,
          hash: sorteoSlot > 0 ? Buffer.from(g.sorteoHash).toString("hex") : null,
        }
      : null;
  const ocupados = new Set(miembros.map((m) => m.turno));
  const turnos = Array.from({ length: g.maxMiembros }, (_, i) => i);
  const finRonda = g.finRonda.toNumber();
  const ahora = await horaCadena();

  return {
    direccion: pk.toBase58(),
    creador: g.creador.toBase58(),
    mint: g.mint.toBase58(),
    boveda: boveda.toBase58(),
    aporte: aTokens(g.aporteU),
    pozo: aTokens(g.aporteU * BigInt(g.maxMiembros)),
    maxMiembros: g.maxMiembros,
    modo: g.modo,
    estado: g.estado,
    rondaActual: g.rondaActual,
    finRonda,
    segundosRestantes: g.estado === "activo" ? Math.max(0, finRonda - ahora) : 0,
    duracionRonda: g.duracionRonda.toNumber(),
    beneficiario: g.estado === "activo" ? (miembros.find((m) => m.turno === g.rondaActual) ?? null) : null,
    miembros,
    faltanPagar: g.estado === "activo" ? miembros.filter((m) => !m.pagado).map((m) => m.nombre) : [],
    turnosLibres: g.estado === "abierto" ? turnos.filter((t) => !ocupados.has(t)) : [],
    garantiaPorTurno: turnos.map((t) => aTokens(garantiaTurno(t, g.maxMiembros, g.aporteU, g.modo, g.garantiaRondas))),
    saldoBoveda: aTokens(saldoBoveda),
    sorteo,
    garantiaRondas: g.garantiaRondas,
    faltante: aTokens(BigInt(g.faltante.toString())),
  };
}
