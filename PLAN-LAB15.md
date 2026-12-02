# Plan Lab 15 — Notificaciones (PomodoroTec)

Repo base: https://github.com/BparejaTec/PomodoroTec.git
Herramientas detectadas: Android Studio (snap), SDK en `~/Android/Sdk`, AVD `Medium_Phone`, `adb`, `gh`, `git`.
No hay ffmpeg: los videos se graban con `adb shell screenrecord` (máx. 3 min por clip, mp4).

## Reparto
| Quién | Hace |
|---|---|
| **Claude** | fork + clone, build, emulador, permisos, commits, grabar videos, capturas, informe .docx |
| **DeepSeek** | escribir código Kotlin (personalización de notificaciones, tarea extra) a partir de prompts que yo armo con el código real pegado |
| **Tú** | pegar prompts en DeepSeek y devolverme la respuesta; redactar con tus palabras las partes "No IA"; inscribirte en el Sheet de mejoras |

## Fase 1 — Proyecto base (6 pts) · ~15 min · Claude
1. `gh repo fork BparejaTec/PomodoroTec --clone` dentro de `LAB15/` (necesito tu OK: crea el fork en tu GitHub).
2. `./gradlew assembleDebug`, arrancar `Medium_Phone`, `adb install`, `adb shell pm grant ... POST_NOTIFICATIONS`.
3. Truco para evidencias: rama/commit `test: duraciones cortas` (25 min → 25 s, 5 min → 5 s) para que se vean las 3 notificaciones en un solo video; luego se revierte.
4. Evidencias: `01-iniciar.png`, `02-fin-concentracion.png`, `03-fin-descanso.png`, `video1-base.mp4` + captura de la bandeja de notificaciones (`adb shell cmd statusbar expand-notifications`).

## Fase 2 — Explicaciones · ~10 min
- Yo leo el ViewModel y te dejo un **esquema** (estados, CountDownTimer, flujo) en `LAB15/notas-explicacion.md`.
- Tú lo redactas con tus palabras (la guía dice "No IA" → no copies mi texto tal cual).
- Pregunta "¿buen uso de notificaciones?": te doy viñetas de ideas, tú redactas.

## Fase 3 — Personalizar notificaciones (8 pts) · ~20 min · DeepSeek
Cuando tenga el código, te paso **Prompt A** con los archivos pegados. Lo que pediremos:
- canales separados (concentración / descanso) con importancia distinta
- iconos y colores por estado, `BigTextStyle`, emoji en título
- notificación de progreso (ongoing) con tiempo restante
- acciones: **Pausar / Saltar** (BroadcastReceiver) y tap que abre la app
- vibración/sonido distinto al terminar
Yo aplico el código, compilo, corrijo errores (si son grandes → **Prompt B** de fix a DeepSeek), commit por cambio y grabo `video2-personalizado.mp4` + capturas.

## Fase 4 — Puntos adicionales (opcional, +5 a +15)
1. Tú abres el Sheet "Mejoras a pomodoro", eliges tarea fácil/media libre y pones tu nombre (no puedo hacerlo por ti).
2. **Prompt C** a DeepSeek con la tarea + código.
3. Yo: rama `feature/...`, commits, push al fork, `gh pr create --base develop` al repo del profe (te confirmo antes de abrir el PR), video + screenshot del PR.
Plazo: domingo 28 de junio, mediodía.

## Fase 5 — Informe · ~15 min · Claude + tú
- Copia `-resuelto.docx` de la guía con capturas insertadas, enlaces al repo y videos.
- Tú: reflexión, pregunta de observación (lo difícil + cómo usaste IA: Claude para orquestar/evidencias, DeepSeek para código).

## Commits (puntaje guiado)
Conventional commits, uno por cambio: `chore: configurar proyecto`, `feat(notif): canales separados`, `feat(notif): acciones pausar/saltar`, `docs: explicación notificaciones`, etc.

## Siguiente paso
Dame OK para el fork → hago Fase 1 completa y te traigo el Prompt A ya armado.
