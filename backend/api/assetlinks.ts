// GET /.well-known/assetlinks.json (rewrite en vercel.json)
// Phantom verifica la identidad de la app con este archivo. Se sirve desde una función para que el
// Content-Type sea exactamente "application/json": como archivo estático, Vercel le agrega "; charset=utf-8".

import type { VercelRequest, VercelResponse } from "@vercel/node";
import enlaces from "../lib/assetlinks.json" with { type: "json" };

const cuerpo = Buffer.from(JSON.stringify(enlaces));

export default function handler(_req: VercelRequest, res: VercelResponse) {
  res.statusCode = 200;
  res.setHeader("Content-Type", "application/json");
  res.setHeader("Cache-Control", "public, max-age=300");
  res.end(cuerpo);
}
