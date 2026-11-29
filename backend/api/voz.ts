import type { VercelRequest, VercelResponse } from "@vercel/node";
import { ErrorPasanaku, aJson } from "../lib/pasanaku/index.js";

type TipoVoz = "bienvenida" | "sorteo" | "aporte" | "pozo" | "moroso";

const TIPOS = new Set<TipoVoz>(["bienvenida", "sorteo", "aporte", "pozo", "moroso"]);
const CAMPOS = new Set(["tipo", "nombre", "beneficiario", "monto", "faltan", "idioma"]);
const cache = new Map<string, Buffer>();

function texto(valor: unknown, campo: string): string {
  if (typeof valor !== "string" || !/^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]{1,20}$/.test(valor)) {
    throw new ErrorPasanaku("voz_invalida", `El campo ${campo} debe tener hasta 20 letras y espacios`);
  }
  return valor;
}

function numero(valor: unknown, campo: string): number {
  if (typeof valor !== "number" || !Number.isFinite(valor) || valor < 0 || valor > 1000) {
    throw new ErrorPasanaku("voz_invalida", `El campo ${campo} debe ser un número entre 0 y 1000`);
  }
  return valor;
}

function armarTexto(body: Record<string, unknown>): string {
  if (Object.keys(body).some((campo) => !CAMPOS.has(campo))) {
    throw new ErrorPasanaku("voz_invalida", "Solo se aceptan los campos de la plantilla de voz");
  }
  if (typeof body.tipo !== "string" || !TIPOS.has(body.tipo as TipoVoz)) {
    throw new ErrorPasanaku("voz_invalida", "El tipo de voz no es válido");
  }

  if (body.idioma !== undefined && body.idioma !== "es" && body.idioma !== "en") {
    throw new ErrorPasanaku("voz_invalida", "El idioma debe ser es o en");
  }
  if (body.idioma === "en") {
    switch (body.tipo as TipoVoz) {
      case "bienvenida":
        return `Hi ${texto(body.nombre, "nombre")}. Welcome to your pasanaku. Here, nobody can run off with the money.`;
      case "sorteo":
        return `The turns have been drawn. ${texto(body.nombre, "nombre")} collects first.`;
      case "aporte": {
        const faltan = numero(body.faltan, "faltan");
        return `${texto(body.nombre, "nombre")} paid. ${faltan} to go.`;
      }
      case "pozo":
        return `Everyone paid. ${texto(body.beneficiario, "beneficiario")} received ${numero(body.monto, "monto")} dollars.`;
      case "moroso":
        return `${texto(body.nombre, "nombre")} did not pay. Their guarantee covered the payment. ${texto(body.beneficiario, "beneficiario")} received ${numero(body.monto, "monto")} dollars.`;
    }
  }

  switch (body.tipo as TipoVoz) {
    case "bienvenida":
      return `Hola ${texto(body.nombre, "nombre")}. Bienvenido a tu pasanaku. Aquí nadie puede irse con la plata.`;
    case "sorteo":
      return `Se sortearon los turnos. ${texto(body.nombre, "nombre")} cobra primero.`;
    case "aporte": {
      const faltan = numero(body.faltan, "faltan");
      return `${texto(body.nombre, "nombre")} aportó. ${faltan === 1 ? "Falta" : "Faltan"} ${faltan}.`;
    }
    case "pozo":
      return `Ya pagaron todos. ${texto(body.beneficiario, "beneficiario")} recibió ${numero(body.monto, "monto")} dólares.`;
    case "moroso":
      return `${texto(body.nombre, "nombre")} no pagó. Su garantía cubrió el aporte. ${texto(body.beneficiario, "beneficiario")} recibió ${numero(body.monto, "monto")} dólares.`;
  }
}

export default async function handler(req: VercelRequest, res: VercelResponse) {
  try {
    if (req.method !== "POST") throw new ErrorPasanaku("metodo_no_permitido", "Usa POST", 405);
    if (!process.env.ELEVENLABS_API_KEY || !process.env.ELEVENLABS_VOICE_ID) {
      throw new ErrorPasanaku("voz_no_configurada", "La voz no está configurada", 503);
    }
    const body = typeof req.body === "string" ? JSON.parse(req.body) : (req.body ?? {});
    if (!body || typeof body !== "object" || Array.isArray(body)) {
      throw new ErrorPasanaku("voz_invalida", "El cuerpo debe ser un objeto JSON");
    }
    const salida = armarTexto(body as Record<string, unknown>);
    let audio = cache.get(salida);
    if (!audio) {
      const respuesta = await fetch(`https://api.elevenlabs.io/v1/text-to-speech/${encodeURIComponent(process.env.ELEVENLABS_VOICE_ID)}`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "xi-api-key": process.env.ELEVENLABS_API_KEY },
        body: JSON.stringify({ text: salida, model_id: "eleven_multilingual_v2" }),
      });
      if (!respuesta.ok) throw new ErrorPasanaku("voz_no_disponible", "No se pudo generar la voz", 502);
      audio = Buffer.from(await respuesta.arrayBuffer());
      cache.set(salida, audio);
    }
    res.setHeader("Content-Type", "audio/mpeg");
    res.status(200).send(audio);
  } catch (e) {
    const { estado, cuerpo } = aJson(e instanceof SyntaxError ? new ErrorPasanaku("json_invalido", "El cuerpo no es JSON válido") : e);
    res.status(estado).json(cuerpo);
  }
}
