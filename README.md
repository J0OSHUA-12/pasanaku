# Pasanaku antifraude

![Pasanaku: nadie puede irse con la plata](backend/public/og.png)

Un pasanaku (ahorro rotativo entre amigos o familia) donde nadie puede irse con la plata.
El dinero no lo guarda ninguna persona: lo guarda un programa en Solana.

- Al unirse, cada uno deja una **garantía** en una bóveda que solo controla el programa.
- Cada ronda todos aportan, y el pozo llega **solo** al que le toca.
- Si alguien no paga, **su garantía paga por él**, y el que cobra recibe igual.
- El grupo elige la garantía: **blindada** (cubre todo, nadie pierde nunca) o **de confianza** (solo algunas cuotas, para que los primeros turnos reciban su plata casi como un préstamo sin intereses, como en el pasanaku de siempre).
- Los turnos se eligen al unirse o se sortean. El sorteo usa un bloque de Solana que nadie conocía, así que cualquiera puede comprobarlo.
- Grupos de 2 a 10 personas, con cuotas diarias, semanales, quincenales o mensuales (y una de 1 minuto para la demo).

## El problema

En Bolivia el pasanaku es una forma muy común de ahorrar: un grupo pone la misma plata cada semana o cada mes, y cada vez cobra uno. Funciona con confianza, y ahí está el riesgo:
- El que ya cobró deja de pagar.
- El que guarda la plata desaparece con ella.
- Nadie puede comprobar si el sorteo de turnos fue limpio.

**Usuario:** grupos de vecinos, comerciantes, compañeros de trabajo y familias que ya hacen pasanaku con efectivo o con QR.

**Qué hay hoy:** el Pasanaku digital de BancoSol, Juntemos, PasanaQ (ahora Sommos) y otras apps llevan la cuenta o mueven la plata entre cuentas, pero ninguna garantiza el pago: todas aclaran que no responden si alguien deja de pagar. Pasanaku es la primera que lo **garantiza con reglas que nadie puede saltarse**.

**Por qué en dólares digitales:** la inflación de 2025 en Bolivia (20 %) castiga a los últimos turnos: cuando les toca, la plata compra menos. Con un dólar digital (USDC; en Devnet, pUSDC de prueba) el pozo mantiene su valor y no hace falta conseguir billetes.

## Pruébalo (Devnet)

1. Instala **Phantom** en Android y activa el modo de pruebas: *Settings → Developer Settings → Testnet Mode → Solana Devnet*.
2. Instala el APK de la app desde [Releases](../../releases/latest).
3. En la app:
   - Al abrirla eliges el idioma (español o inglés) y un tutorial de 5 pasos explica cómo funciona. Después, el menú de abajo: **Inicio · Mis pasanakus · Crear · Ayuda**.
   - Conecta Phantom y toca **Pedir pUSDC de prueba**.
   - Crea un pasanaku (cuota, frecuencia, personas, sorteo o turno elegido, garantía blindada o de confianza) y comparte las reglas y el enlace por WhatsApp. Los demás se unen desde su teléfono.
   - Con el grupo lleno, se sortean los turnos y cada ronda todos aportan.
   - Si la ronda vence y alguien no pagó, cualquiera toca **Cubrir con la garantía** y el pozo se paga igual.
   - Cada teléfono lo anuncia en voz alta ("Ana no pagó. Su garantía cubrió el aporte…").

- Backend: https://pasanaku-chi.vercel.app
- Video demo: _pendiente_

## Así se ve

| | | |
| :---: | :---: | :---: |
| ![Tutorial](docs/capturas/tutorial.png) | ![Inicio](docs/capturas/inicio.png) | ![Crear con garantía de confianza](docs/capturas/crear.png) |
| Tutorial de bienvenida | Inicio y menú | Garantía blindada o de confianza |
| ![Esperando gente](docs/capturas/grupo.png) | ![Sorteo](docs/capturas/sorteo.png) | ![Ronda activa](docs/capturas/ronda.png) |
| Esperando gente | El orden del sorteo, con el bloque de Solana que lo decidió | Ana cobró y empieza la ronda 2 |

Diseño sobrio, de banco: fondo gris claro, tarjetas blancas con borde fino, azul marino para las acciones y un dorado discreto de acento. El aguayo queda como una franja fina arriba de cada pantalla, como firma de la marca. La app se mueve con sentido, sin adornos: tutorial paso a paso, cuenta regresiva en anillo, montos que se actualizan solos, avisos cuando alguien se une, aporta o cobra, y el orden del sorteo que aparece fila por fila con el bloque de Solana que lo decidió. Toda la app y los avisos de voz están en español y en inglés; el idioma se cambia en Ayuda. Si Android tiene "Quitar animaciones" activado, las animaciones decorativas se apagan.

## Desplegado en Devnet

| Qué | Dirección |
| --- | --- |
| Programa | [`2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL`](https://explorer.solana.com/address/2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL?cluster=devnet) |
| Token de prueba (pUSDC, 6 decimales) | [`2U2Ha79ofeqaHdqCt2HBza6ktE4qkzhe1NcYh4XPkmyR`](https://explorer.solana.com/address/2U2Ha79ofeqaHdqCt2HBza6ktE4qkzhe1NcYh4XPkmyR?cluster=devnet) |
| Grupo de ejemplo, jugado desde la app: 3 personas, 3 rondas, un moroso cubierto por su garantía | [`B5i8V49ZJzmxc8S9EVLagiDznfxMhyWZfb2R5YTXN7jh`](https://explorer.solana.com/address/B5i8V49ZJzmxc8S9EVLagiDznfxMhyWZfb2R5YTXN7jh?cluster=devnet) |

Transacciones de ejemplo de ese grupo, firmadas con Phantom desde la app:
- Sorteo de turnos: [`5vRtzcxn…qSq6s`](https://explorer.solana.com/tx/5vRtzcxnxKnqRDB3VZK5jwEDH1v134gMWQ3JZMGgX8fMkmNeM9ui7bu9bSCTMeXM2Jmx8d45GiE22notWJqeSq6s?cluster=devnet)
- La garantía del moroso cubre su aporte: [`312mcKVP…QLtUu`](https://explorer.solana.com/tx/312mcKVPxXY3oAKdrSLgbbYbtPxx9mfY7Ka3MAoYqS2hC93ZbdJ1yXDJAcFRkbKKVXFs3UtvBuMxYvoqqUQQLtUu?cluster=devnet)
- Retiro de la garantía al terminar: [`25mFTcAZ…c9C6Q1`](https://explorer.solana.com/tx/25mFTcAZutRAYA9A64PWqjZvCSwwNhD7Hvy4s7bRExmNHTv29pYuSZSsEzStGuWD3HfE7WbJ82DUxEyBiTc9C6Q1?cluster=devnet)

## Cómo funciona

```
App Android ──(1) pide la transacción──▶ Backend (Vercel)
     │                                      │ la arma sin firmar
     │◀──────────────────────────────────────┘
     │ (2) Phantom la firma (Mobile Wallet Adapter)
     └──(3) transacción firmada──▶ Backend ──▶ Programa Anchor en Devnet
                                              (bóveda PDA con el token SPL)
```

- **Programa (Anchor):** guarda la plata en una bóveda que es una PDA, una dirección sin llave privada. Ninguna persona, ni el creador ni el equipo, puede sacarla: solo se mueve con las reglas del programa. Detalle en [programa/README.md](programa/README.md).
- **Garantía escalonada y elegible:** la blindada alcanza para cubrir todas las rondas que alguien podría dejar de pagar, antes y después de cobrar. La de confianza pone un tope de k cuotas; si alguien debe más, el que cobra recibe menos y el faltante queda registrado en la cadena.
- **Sorteo verificable:** al llenarse el grupo se fija un bloque futuro. Su hash (sysvar SlotHashes), combinado con la dirección del grupo, decide los turnos. La prueba `programa/devnet/prueba-sorteo.mjs` recalcula el sorteo y lo compara.
- **Backend:** arma transacciones sin firmar, lee los grupos de la cadena, reparte fondos de prueba (faucet) y reenvía las transacciones que la wallet ya firmó. No tiene llaves de los usuarios ni puede cambiar lo que firmaron.
- **App:** Kotlin + Jetpack Compose. Firma con Phantom mediante Seeker Connect (Mobile Wallet Adapter). Phantom verifica la identidad de la app con [`/.well-known/assetlinks.json`](https://pasanaku-chi.vercel.app/.well-known/assetlinks.json).
- **Voz (ElevenLabs):** cada teléfono anuncia en voz alta lo que pasa en el grupo, también lo que hacen los demás: quién se unió, el sorteo, quién aportó, quién cobró y cuándo la garantía cubrió a un moroso. Son frases fijas que el backend genera con ElevenLabs en `POST /api/voz`; nunca texto libre.

## Estructura

| Carpeta | Qué hay | Pruebas |
| --- | --- | --- |
| `programa/` | Programa Anchor (Rust) | `cargo test` (LiteSVM) y `programa/devnet/*.mjs` contra Devnet |
| `backend/` | Funciones de Vercel en TypeScript | `npm test` (vitest) y `backend/scripts/probar-*.ts` contra Devnet |
| `app-android/` | App Android | Probada en una tablet Lenovo (Android 11) con Phantom |

## Cómo ejecutarlo

**Programa** (Rust 1.89, Solana CLI 4.1.2, Anchor 1.2.2; en Windows, dentro de WSL):

```bash
cd programa
anchor build
cargo test
```

**Backend** (Node 22):

```bash
cd backend
npm install
npm test
cp .env.example .env.local   # RPC_URL, MINT, FAUCET_SECRET, ELEVENLABS_API_KEY, ELEVENLABS_VOICE_ID
npx vercel dev
```

**App** (JDK 17 y Android SDK):

```bash
cd app-android
./gradlew assembleDebug -Ppasanaku.backend=https://tu-backend.vercel.app
```

Si usas otro backend o otra llave de firma, agrega la huella SHA-256 de tu APK en `backend/lib/assetlinks.json`. Sin eso, Phantom no deja firmar.

## Limitaciones

- Funciona solo en Devnet, con un token de prueba. No hay conversión a bolivianos ni a dólares reales.
- Grupos de 2 a 10 personas. Con garantía de confianza, alguien que deja de pagar más cuotas de las que cubre su garantía hace que el que cobra reciba menos (queda registrado y a la vista).
- En Devnet, una transacción vence unos 40 segundos después de armarse. Si Phantom tarda más en aprobarse, la app la arma de nuevo y la vuelve a pedir.
- El faucet da fondos una vez por hora por wallet; el límite vive en memoria.

## Legalidad

Un pasanaku entre conocidos es un acuerdo privado y lícito en Bolivia. Pasanaku no custodia la plata (la bóveda no tiene dueño), no cobra comisiones, no paga por referidos y solo se entra por invitación, así que no capta dinero del público. Para operar con dinero real habría que evaluar el reglamento de Empresas de Tecnología Financiera de la ASFI (por ejemplo, su sandbox).

## Código previo al hackathon

Ninguno. Todo se escribió durante el hackathon, desde el 27 de noviembre a las 00:00. Partimos de plantillas públicas: `anchor init` y la plantilla Kotlin de Solana Mobile.

## Herramientas

Usamos asistentes de IA (Claude, Codex y Gemini) para programar y revisar código. El diseño, las decisiones y las pruebas son del equipo.

## Licencia

MIT. Ver [LICENSE](LICENSE).

La app usa la tipografía IBM Plex (licencia OFL) y los íconos de Phosphor Icons (licencia MIT). Sus licencias están en [app-android/licencias](app-android/licencias).

## Equipo

Josué, Diego e Isabel.
