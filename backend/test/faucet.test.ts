import { afterEach, describe, expect, it, vi } from "vitest";
import { Keypair } from "@solana/web3.js";

const entorno = vi.hoisted(() => ({ rpc: "https://api.devnet.solana.com" }));

vi.mock("@solana/web3.js", async (importOriginal) => {
  const real = await importOriginal<typeof import("@solana/web3.js")>();
  return { ...real, sendAndConfirmTransaction: vi.fn().mockResolvedValue("firma-de-prueba") };
});

vi.mock("../lib/pasanaku/index.js", async (importOriginal) => {
  const real = await importOriginal<typeof import("../lib/pasanaku/index.js")>();
  return {
    ...real,
    conexion: vi.fn(),
    get RPC_URL() { return entorno.rpc; },
  };
});

function respuesta() {
  const dato: { estado?: number; cuerpo?: unknown } = {};
  const res = {
    status: vi.fn((estado: number) => { dato.estado = estado; return res; }),
    json: vi.fn((cuerpo: unknown) => { dato.cuerpo = cuerpo; return res; }),
  };
  return [dato, res] as const;
}

async function faucet(body: unknown) {
  const { default: handler } = await import("../api/faucet.js");
  const [dato, res] = respuesta();
  await handler({ method: "POST", body } as any, res as any);
  return dato;
}

describe("POST /api/faucet", () => {
  afterEach(() => {
    vi.resetModules();
    vi.unstubAllEnvs();
  });

  it("rechaza una wallet inválida", async () => {
    const dato = await faucet({ wallet: "no-es-una-wallet" });
    expect(dato).toMatchObject({ estado: 400, cuerpo: { error: "direccion_invalida" } });
  });

  it("limita una segunda petición durante una hora", async () => {
    entorno.rpc = "https://api.devnet.solana.com";
    vi.stubEnv("MINT", Keypair.generate().publicKey.toBase58());
    vi.stubEnv("FAUCET_SECRET", JSON.stringify(Array.from(Keypair.generate().secretKey)));
    const wallet = Keypair.generate().publicKey.toBase58();
    expect(await faucet({ wallet })).toMatchObject({ estado: 200 });
    expect(await faucet({ wallet })).toMatchObject({ estado: 429, cuerpo: { error: "ya_pediste" } });
  });

  it("solo permite usar un RPC de Devnet", async () => {
    entorno.rpc = "https://api.mainnet-beta.solana.com";
    const dato = await faucet({ wallet: Keypair.generate().publicKey.toBase58() });
    expect(dato).toMatchObject({ estado: 403, cuerpo: { error: "solo_devnet" } });
  });
});
