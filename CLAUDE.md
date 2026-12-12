# Lista de la Compra

App Kotlin Multiplatform (Android e iOS). Arquitectura: `ARCHITECTURE.md`. Documentación: `docs/`.
Hay una skill por sección en `.claude/skills/` (incluida `base-de-datos` para el esquema Room y `registros-y-reposicion` para Registros de compra y Por reponer).

## Revisión de peticiones

Antes de implementar una petición que cree, cambie o quite funcionalidad, datos, pantallas o código
de la app, lanza el agente `revisor-peticiones` con la petición tal como la escribió el usuario.

- Si devuelve **SIN CHOQUE**, sigue con la tarea sin preguntar.
- Si devuelve **CHOQUE**, no empieces a implementar: enséñale al usuario qué choca, qué implica el
  cambio y las opciones (siempre con la opción de proponer otra), y espera su decisión.
- La decisión del usuario manda, aunque contradiga la recomendación del revisor o las guías del
  proyecto. Implementa lo que elija; si se desvía de una guía, déjalo anotado en el resumen final.
- No hace falta revisar preguntas, explicaciones, ni tareas que no tocan la app (git, documentación,
  scripts sueltos).
