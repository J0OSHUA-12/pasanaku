# Pasanaku antifraude

Un pasanaku (ahorro rotativo entre amigos o familia) donde nadie puede irse con la plata.
El dinero no lo guarda ninguna persona: lo guarda un programa en Solana.

- Al unirse, cada uno deja una **garantía** en una bóveda que solo controla el programa.
- Cada ronda todos aportan, y el pozo llega **solo** al que le toca.
- Si alguien no paga, **su garantía paga por él**, y el que cobra recibe igual.
- Los turnos se eligen al unirse, o se sortean (como en el pasanaku de siempre).

## Desplegado en Devnet

| Qué | Dirección |
| --- | --- |
| Programa | [`2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL`](https://explorer.solana.com/address/2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL?cluster=devnet) |
| Grupo de ejemplo (historia con moroso) | [`4vfStZZAv3vmJJrhGCaVGiGfKbQ6KB8N8kCBX3bhmRnc`](https://explorer.solana.com/address/4vfStZZAv3vmJJrhGCaVGiGfKbQ6KB8N8kCBX3bhmRnc?cluster=devnet) |

## Estructura

- `programa/`: programa Anchor (Rust). Detalle en [programa/README.md](programa/README.md).
  - Pruebas: `cargo test` (LiteSVM).
  - Prueba de punta a punta en Devnet: `programa/devnet`.

## Código previo al hackathon

Ninguno. Todo se escribió durante el hackathon, desde el 27 de noviembre a las 00:00. Partimos de plantillas públicas: `anchor init` y la plantilla Kotlin de Solana Mobile.

## Herramientas

Usamos asistentes de IA (Claude, Codex y Gemini) para programar y revisar código. El diseño, las decisiones y las pruebas son del equipo.

## Equipo

Josué, Diego e Isabel.
