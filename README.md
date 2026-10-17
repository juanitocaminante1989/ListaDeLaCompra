# Lista de la compra

App de listas de la compra, recetas y dieta semanal para **Android e iOS**, escrita en
**Kotlin Multiplatform** con interfaz en **Compose Multiplatform**. Todo el código (datos, lógica y
UI) vive en un único módulo compartido; las apps de cada plataforma solo lo alojan.

Funciones principales:

- **Listas de la compra** con elementos compartidos entre listas, categorías y supermercados.
- **Historial de compras** de cada elemento y **recordatorios** de "toca volver a comprarlo" (Android).
- **Recetas** con ingredientes, preparación (con lectura en voz alta) y su propia lista de la compra.
- **Dieta semanal**: planificar recetas por día y comida, con repetición semanal, y ver **qué
  ingredientes faltan** respecto a una lista de referencia.
- **Copias de seguridad**: exportar/importar JSON y exportar/importar la base de datos SQLite.
- Español e inglés, tema claro/oscuro y 6 paletas de color.

## Empieza aquí

| Quiero…                                         | Lee                                                         |
|-------------------------------------------------|-------------------------------------------------------------|
| Compilar, ejecutar y lanzar los tests           | [docs/01-primeros-pasos.md](docs/01-primeros-pasos.md)      |
| Entender cómo está organizado el código         | [docs/02-arquitectura.md](docs/02-arquitectura.md) y [ARCHITECTURE.md](ARCHITECTURE.md) |
| Conocer las tablas, relaciones y migraciones    | [docs/03-modelo-de-datos.md](docs/03-modelo-de-datos.md)    |
| Saber las reglas de negocio de cada función     | [docs/04-dominio-y-reglas.md](docs/04-dominio-y-reglas.md)  |
| Tocar pantallas, navegación, tema o textos      | [docs/05-presentacion.md](docs/05-presentacion.md)          |
| Tocar código específico de Android o iOS        | [docs/06-plataformas.md](docs/06-plataformas.md)            |
| Copias, ajustes, datos iniciales, recordatorios | [docs/07-datos-y-ajustes.md](docs/07-datos-y-ajustes.md)    |
| Hacer un cambio (receta paso a paso)            | [docs/08-guia-de-contribucion.md](docs/08-guia-de-contribucion.md) |
| Qué hace cada clase/archivo (referencia)         | [docs/10-referencia-de-clases.md](docs/10-referencia-de-clases.md) |
| Glosario y problemas conocidos                  | [docs/09-glosario-y-problemas-conocidos.md](docs/09-glosario-y-problemas-conocidos.md) |

## Resumen técnico

| Aspecto            | Elección                                                                 |
|--------------------|--------------------------------------------------------------------------|
| Lenguaje           | Kotlin 2.4.20                                                            |
| UI                 | Compose Multiplatform + Material 3, navegación type-safe                 |
| Arquitectura       | MVVM + Clean Architecture (`presentation` → `domain` ← `data`)           |
| Base de datos      | Room multiplataforma (SQLite embebido `BundledSQLiteDriver`), esquema v10 |
| Ajustes            | DataStore Preferences                                                    |
| Inyección          | Koin 4 (`singleOf`/`factoryOf`/`viewModelOf`), grafo verificado en test  |
| Asincronía         | Coroutines + Flow                                                        |
| Fechas             | kotlinx-datetime + `kotlin.time.Clock` inyectado                         |
| Serialización      | kotlinx-serialization (JSON de copias de seguridad)                      |
| Segundo plano      | WorkManager (solo Android)                                               |
| Build              | Gradle 9.6 (wrapper), AGP 9.4, JDK 25 para el daemon, `minSdk 24`, `compileSdk 37` |

## Estructura del repositorio

```
.
├── app/                 Aplicación Android: Application + MainActivity + manifest (≈ 65 líneas de Kotlin)
├── shared/              TODO el código: dominio, datos, UI, DI, tests
│   ├── src/commonMain   Código común (la inmensa mayoría)
│   ├── src/androidMain  Implementaciones Android de lo que es específico de plataforma
│   ├── src/iosMain      Implementaciones iOS
│   ├── src/commonTest   Tests comunes (JVM/nativo)
│   ├── src/androidHostTest  Tests que necesitan JVM (KoinGraphTest)
│   └── schemas/         Esquemas JSON de Room, uno por versión (1..10) — se versionan en git
├── iosApp/              Proyecto Xcode (SwiftUI mínimo que aloja Compose)
├── gradle/libs.versions.toml   Catálogo de versiones
├── ARCHITECTURE.md      Reglas de arquitectura (leer antes de escribir código)
└── docs/                Esta documentación
```

## Repositorio y ramas

Remoto: `github.com/juanitocaminante1989/ListaDeLaCompra`. Flujo: ramas `feature/*`, `fix/*` y
`refactor/*` que se integran en **`dev`**; `master` es la rama principal. Más detalle en la
[guía de contribución](docs/08-guia-de-contribucion.md#flujo-de-git).
