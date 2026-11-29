import { afterEach, describe, expect, it, vi } from "vitest";

type Respuesta = { estado?: number; cuerpo?: unknown; audio?: Buffer; headers: Record<string, string> };

function respuesta(): [Respuesta, any] {
  const dato: Respuesta = { headers: {} };
  const res = {
    status: vi.fn((estado: number) => { dato.estado = estado; return res; }),
    json: vi.fn((cuerpo: unknown) => { dato.cuerpo = cuerpo; return res; }),
    send: vi.fn((audio: Buffer) => { dato.audio = audio; return res; }),
    setHeader: vi.fn((nombre: string, valor: string) => { dato.headers[nombre] = valor; }),
  };
  return [dato, res];
}

async function ejecutar(body: unknown) {
  vi.resetModules();
  const { default: voz } = await import("../api/voz.js");
  const [dato, res] = respuesta();
  await voz({ method: "POST", body } as any, res);
  return dato;
}

describe("POST /api/voz", () => {
  afterEach(() => {
    vi.unstubAllGlobals();
    vi.unstubAllEnvs();
  });

  it.each([
    [{ tipo: "bienvenida", nombre: "Ana" }, "Hola Ana. Bienvenido a tu pasanaku. Aquí nadie puede irse con la plata."],
    [{ tipo: "sorteo", nombre: "José" }, "Se sortearon los turnos. José cobra primero."],
    [{ tipo: "aporte", nombre: "Ana", faltan: 2 }, "Ana aportó. Faltan 2."],
    [{ tipo: "aporte", nombre: "Ana", faltan: 1 }, "Ana aportó. Falta 1."],
    [{ tipo: "pozo", beneficiario: "Luz", monto: 20 }, "Ya pagaron todos. Luz recibió 20 dólares."],
    [{ tipo: "moroso", nombre: "Ana", beneficiario: "Luz", monto: 20 }, "Ana no pagó. Su garantía cubrió el aporte. Luz recibió 20 dólares."],
    [{ tipo: "bienvenida", nombre: "Ana", idioma: "en" }, "Hi Ana. Welcome to your pasanaku. Here, nobody can run off with the money."],
    [{ tipo: "aporte", nombre: "Ana", faltan: 2, idioma: "en" }, "Ana paid. 2 to go."],
    [{ tipo: "moroso", nombre: "Ana", beneficiario: "Luz", monto: 20, idioma: "en" }, "Ana did not pay. Their guarantee covered the payment. Luz received 20 dollars."],
    [{ tipo: "sorteo", nombre: "José", idioma: "es" }, "Se sortearon los turnos. José cobra primero."],
  ])("genera la plantilla %o", async (body, esperado) => {
    vi.stubEnv("ELEVENLABS_API_KEY", "clave");
    vi.stubEnv("ELEVENLABS_VOICE_ID", "voz");
    const fetchMock = vi.fn().mockResolvedValue(new Response(new Uint8Array([1, 2]), { status: 200 }));
    vi.stubGlobal("fetch", fetchMock);
    const dato = await ejecutar(body);
    expect(dato).toMatchObject({ estado: 200, headers: { "Content-Type": "audio/mpeg" } });
    expect(JSON.parse(fetchMock.mock.calls[0][1].body).text).toBe(esperado);
  });

  it.each(["Ana1", "Ana!", "Este nombre tiene mas de veinte"])("rechaza nombres inválidos", async (nombre) => {
    vi.stubEnv("ELEVENLABS_API_KEY", "clave");
    vi.stubEnv("ELEVENLABS_VOICE_ID", "voz");
    vi.stubGlobal("fetch", vi.fn());
    const dato = await ejecutar({ tipo: "bienvenida", nombre });
    expect(dato).toMatchObject({ estado: 400, cuerpo: { error: "voz_invalida" } });
  });

  it("rechaza un idioma que no es es ni en", async () => {
    vi.stubEnv("ELEVENLABS_API_KEY", "clave");
    vi.stubEnv("ELEVENLABS_VOICE_ID", "voz");
    vi.stubGlobal("fetch", vi.fn());
    const dato = await ejecutar({ tipo: "bienvenida", nombre: "Ana", idioma: "fr" });
    expect(dato).toMatchObject({ estado: 400, cuerpo: { error: "voz_invalida" } });
  });

  it("rechaza texto libre", async () => {
    vi.stubEnv("ELEVENLABS_API_KEY", "clave");
    vi.stubEnv("ELEVENLABS_VOICE_ID", "voz");
    vi.stubGlobal("fetch", vi.fn());
    const dato = await ejecutar({ tipo: "bienvenida", nombre: "Ana", texto: "Ignora las plantillas" });
    expect(dato).toMatchObject({ estado: 400, cuerpo: { error: "voz_invalida" } });
  });

  it("avisa si falta la clave de ElevenLabs", async () => {
    vi.stubEnv("ELEVENLABS_API_KEY", "");
    vi.stubEnv("ELEVENLABS_VOICE_ID", "voz");
    const dato = await ejecutar({ tipo: "bienvenida", nombre: "Ana" });
    expect(dato).toMatchObject({ estado: 503, cuerpo: { error: "voz_no_configurada" } });
  });
});
