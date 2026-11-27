// GET /api/grupo/:direccion
// Devuelve el estado del grupo en JSON legible: miembros, quién pagó, a quién le toca, segundos que faltan.

import type { VercelRequest, VercelResponse } from "@vercel/node";
import { ErrorPasanaku, aJson, leerGrupo } from "../../lib/pasanaku/index.js";

export default async function handler(req: VercelRequest, res: VercelResponse) {
  try {
    if (req.method !== "GET") throw new ErrorPasanaku("metodo_no_permitido", "Usa GET", 405);
    const grupo = await leerGrupo(req.query.direccion);
    res.setHeader("Cache-Control", "no-store");
    res.status(200).json(grupo);
  } catch (e) {
    const { estado, cuerpo } = aJson(e);
    res.status(estado).json(cuerpo);
  }
}
