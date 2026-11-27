import { describe, expect, it } from "vitest";
import { ErrorPasanaku, aJson } from "../lib/pasanaku/errores.js";

describe("aJson", () => {
  it("conserva el formato público del error", () => {
    expect(aJson(new ErrorPasanaku("codigo_corto", "Texto en español", 418))).toEqual({
      estado: 418,
      cuerpo: { error: "codigo_corto", mensaje: "Texto en español" },
    });
  });
});
