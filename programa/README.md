# Programa Anchor de Pasanaku

Program ID (Devnet): `2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL`

El programa guarda la plata y las reglas del pasanaku. Nadie, ni el creador del grupo ni el equipo, tiene una instrucción para sacar la plata a su gusto: solo se mueve con las reglas de abajo.

## Las dos cuentas

| Cuenta | Dirección (PDA) | Qué guarda |
| --- | --- | --- |
| `Grupo` | semillas `"grupo"`, creador, id (u64, little endian) | aporte, número de miembros, modo de turnos, estado, ronda actual, fin de la ronda y la lista de miembros (máximo 10) y el tope de garantía |
| Bóveda | semillas `"boveda"`, grupo | cuenta de tokens cuya dueña es la PDA del grupo. Aquí entran garantías y aportes |

Una PDA es una dirección sin llave privada. Solo el programa puede firmar por ella, por eso la bóveda es segura.

Cada miembro guarda: wallet, nombre (hasta 20 bytes), turno, garantía disponible, deuda, si pagó la ronda actual, si ya cobró y cuántas veces fue moroso.

## Las instrucciones

1. **`crear_grupo(id, aporte, max_miembros, duracion_ronda, modo, garantia_rondas)`**: crea el grupo y la bóveda. Valida de 2 a 10 miembros, un tope de garantía de 0 (completa) a n − 1 cuotas, aporte mayor que cero y rondas de 10 segundos a 31 días. El creador no recibe ningún poder especial; si quiere participar, se une como cualquiera.
2. **`unirse(nombre, turno)`**: el miembro elige un turno libre y deposita la garantía que calcula el programa. Cuando se llena el grupo, arranca la ronda 0 y su reloj.
3. **`aportar(ronda)`**: el miembro paga su aporte a la bóveda. Si era el último que faltaba, en la misma transacción se paga el pozo al que le toca. Se pide el número de ronda para que una transacción vieja no pague la ronda siguiente sin querer.
4. **`cubrir_moroso(ronda)`**: cuando vence la ronda, cualquiera puede llamarla. La garantía de cada uno que no pagó pone su aporte y se paga el pozo.

`aportar` y `cubrir_moroso` usan la misma rutina interna, `liquidar_ronda`, en `src/instructions/liquidar.rs`.

## La garantía escalonada

Con *n* miembros y el turno *i* contado desde 0:

    garantía = máx(i, n − 1 − i) × aporte

- Antes de cobrar, alguien puede fallar hasta *i* rondas: la garantía lo cubre.
- Después de cobrar, todavía debe *n − 1 − i* rondas: la garantía también lo cubre.

Con 3 miembros y 1 de aporte, los turnos 0, 1 y 2 dejan 2, 1 y 2. Por eso "nadie puede irse con la plata" es cierto: si el primero cobra y desaparece, su garantía paga las dos rondas que debe.

**Regla del descuento:** si alguien usa su garantía antes de cobrar, esa parte queda como deuda. Al cobrar, se le descuenta del pozo y vuelve a su garantía. Así la garantía siempre alcanza para lo que falta.

Caso extremo: si una garantía no alcanzara, se paga lo que haya y la diferencia queda registrada en `faltante`. El grupo nunca queda trabado.

## Garantía blindada o de confianza

`garantia_rondas` elige el tope:

- **0 = blindada:** la garantía escalonada de arriba, completa. Nadie pierde nunca.
- **k > 0 = de confianza:** cada uno deja como máximo k cuotas: `garantía = mín(fórmula, k) × aporte`. Los primeros turnos reciben su plata casi como un préstamo sin intereses, como en el pasanaku de siempre. Si alguien debe más que su garantía, el que cobra recibe menos y la diferencia queda en `faltante`, a la vista de todos.

El campo `garantia_rondas` va al final de la cuenta `Grupo`: los grupos creados antes se siguen leyendo (allí vale 0, blindada).

## Qué protege el programa

- La cuenta que recibe el pozo se compara con la wallet guardada del beneficiario: nadie puede desviarlo.
- La bóveda y el grupo se verifican por sus semillas: no se puede pasar una bóveda falsa.
- Cada miembro paga desde una cuenta suya y del mismo token.
- Solo se acepta el programa Token clásico (como USDC). Así no hay comisiones de transferencia escondidas que descuadren la bóveda.
- Todas las sumas fallan con error en vez de dar la vuelta.

## Eventos

`GrupoCreado`, `MiembroUnido`, `GrupoActivo`, `AporteRecibido`, `MorosoCubierto`, `PozoPagado` y `GrupoTerminado`. La app los usa para anunciar con voz lo que pasó.

## Siguientes piezas

- `sortear`: modo Sorteo con el hash de un slot futuro (hoy `crear_grupo` lo rechaza con `ModoNoDisponible`).
- `retirar_garantia`: al terminar, cada uno recupera lo que queda de su garantía.
- Salir de un grupo que nunca se llenó.

## Compilar y probar

Requisitos: Rust, Solana CLI 4.1.2 y Anchor 1.2.2 (en Linux o WSL).

```bash
cd programa
anchor build                 # compila y genera el IDL en target/idl
cargo test                   # pruebas con LiteSVM, sin validador
```

Las pruebas (`programs/pasanaku/tests/flujo.rs`) cubren la historia completa con un moroso, la regla del descuento y los errores: turno ocupado, pagar dos veces, cobrar antes de tiempo, desviar el pozo, entre otros.

Prueba de punta a punta en Devnet, con el programa ya desplegado:

```bash
cd programa/devnet
npm install
node prueba-devnet.mjs
```

El IDL para el backend y la app está en `idl/pasanaku.json` (y los tipos de TypeScript en `idl/pasanaku.ts`).
