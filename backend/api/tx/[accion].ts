// POST /api/tx/{crear,unirse,aportar,cubrir}
// Recibe la wallet del usuario (y el grupo) y devuelve la transacción sin firmar en base64.
// El backend nunca firma ni toca plata.

import type { VercelRequest, VercelResponse } from "@vercel/node";
import { ErrorPasanaku, aJson, armarAportar, armarCrear, armarCubrir, armarUnirse } from "../../lib/pasanaku/index.js";

const armadores = {
  crear: armarCrear,
  unirse: armarUnirse,
  aportar: armarAportar,
  cubrir: armarCubrir,
} as const;

export default async function handler(req: VercelRequest, res: VercelResponse) {
  try {
    if (req.method !== "POST") throw new ErrorPasanaku("metodo_no_permitido", "Usa POST", 405);
    const accion = String(req.query.accion ?? "");
    if (!(accion in armadores)) throw new ErrorPasanaku("accion_desconocida", `No existe la acción ${accion}`, 404);
    const body = typeof req.body === "string" ? JSON.parse(req.body) : (req.body ?? {});
    const resultado = await armadores[accion as keyof typeof armadores](body);
    res.status(200).json(resultado);
  } catch (e) {
    const { estado, cuerpo } = aJson(e instanceof SyntaxError ? new ErrorPasanaku("json_invalido", "El cuerpo no es JSON válido") : e);
    res.status(estado).json(cuerpo);
  }
}
