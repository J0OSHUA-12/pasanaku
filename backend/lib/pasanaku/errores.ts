// Errores con un código corto y un mensaje en español, listos para responder como JSON:
// { "error": "codigo_corto", "mensaje": "texto en español" }

export class ErrorPasanaku extends Error {
  constructor(
    public readonly codigo: string,
    mensaje: string,
    public readonly estado: number = 400,
  ) {
    super(mensaje);
  }
}

export function aJson(e: unknown): { estado: number; cuerpo: { error: string; mensaje: string } } {
  if (e instanceof ErrorPasanaku) {
    return { estado: e.estado, cuerpo: { error: e.codigo, mensaje: e.message } };
  }
  console.error(e);
  return { estado: 500, cuerpo: { error: "error_interno", mensaje: "Algo salió mal. Intenta de nuevo." } };
}
