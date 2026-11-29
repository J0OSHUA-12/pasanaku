# Pasanaku antifraude — guía para asistentes de IA

Proyecto del equipo de Josué, Diego e Isabel para el hackathon Dev3pack x Solana (27 al 29 de noviembre de 2026).

Josué lidera el proyecto y aprueba el diseño. Usamos asistentes de IA para programar y revisar código. Nada entra a `main` sin revisión y sin las pruebas en verde.

## Cómo trabajamos
- Primero el diseño, después el código: cada pieza se aprueba antes de programarla.
- Una pieza a la vez, probada en Devnet antes de pasar a la siguiente.
- Cada tarea va en su propia rama y entra a `main` después de revisarla.
- El trabajo de cada integrante llega en su rama y se integra con un pull request, sin reescribir su historia.
- Explicaciones en español, claras y paso a paso.
- Si algo pone en riesgo la entrega (sábado 28, 23:00, hora de Bolivia), se avisa y se propone un recorte.

## Reglas del hackathon
- Repo público al entregar; el README indica qué es previo al hackathon.
- Programa Anchor desplegado en Devnet, con sus direcciones en el README.
- Video de menos de 3 minutos.

## Entrega: lo que falta (actualizado el 28-nov a las 21:20)
La app 1.3, el programa y el backend están terminados, desplegados y probados con Phantom en un teléfono real. No hace falta tocarlos.

Solo falta completar el README con lo que manda el equipo:
1. **Video demo:** en `README.md`, cambiar la línea `- Video demo: _pendiente_` por `- Video demo: <enlace>`. Es un video de YouTube (no listado) o Loom; comprobar que el enlace abre en una ventana de incógnito.
2. **Roles:** en la sección `## Equipo` del README, cambiar "Josué, Diego e Isabel." por una línea por persona con su rol, como lo mande cada uno.
3. Hacerlo en una rama nueva, con commit, push, pull request y merge (`gh pr merge --merge`). No reescribir la historia.

Para el formulario del dashboard de Dev3pack (lo envía Josué):
- Repo: https://github.com/J0OSHUA-12/pasanaku
- APK: https://github.com/J0OSHUA-12/pasanaku/releases/latest
- Programa en Devnet: `2h2b7htabcFbx2UkK1YQjbFWXBh4nydmZPhRYfFh8brL`
- Enlace del video, tracks (Solana Mobile, ElevenLabs, premio local Bolivia, Solana global), integrantes y la declaración de uso de IA si la piden.
- Confirmar la hora de cierre del domingo 29 en el dashboard y guardar la confirmación de entrega.
