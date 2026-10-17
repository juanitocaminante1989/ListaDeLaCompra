# 8. Guía de contribución

Recetas paso a paso para los cambios más habituales, el flujo de Git y la lista de comprobación
antes de abrir un PR. **Lee antes [ARCHITECTURE.md](../ARCHITECTURE.md)**: las reglas de dependencias
se hacen cumplir en revisión.

## Antes de empezar: las 6 reglas que más se rompen

1. `domain` no importa nada de `data`, `presentation` ni de frameworks (Room, Compose, Android).
2. `presentation` habla **solo con casos de uso**. Ningún ViewModel toca un repositorio o DAO.
3. Las **reglas de negocio** van en casos de uso o funciones puras de `domain`, **no** en DAOs ni
   repositorios (esos solo persisten) ni en composables.
4. Varias escrituras que deben ir juntas ⇒ `TransactionRunner` dentro del caso de uso.
5. Nunca `Clock.System` salvo en `clockModule`; inyecta `Clock`.
6. Cada cadena visible va en `values/strings.xml` **y** `values-en/strings.xml`.

---

## Receta A: añadir una funcionalidad con datos (de abajo arriba)

Ejemplo: "añadir una nota a cada elemento".

1. **Modelo de dominio** — `domain/model/Item.kt`: añade `val note: String = ""` (con valor por
   defecto para no romper constructores existentes).
2. **Entidad** — `data/local/entity/ItemEntity.kt`: añade la columna.
3. **Migración** — ver [Receta B](#receta-b-cambiar-el-esquema-de-la-base-de-datos) (obligatoria).
4. **DAO** — `ShoppingItemDao`: consulta/actualización necesarias (solo SQL).
5. **Mapper** — `data/mapper/…Mapper.kt`: mapea el campo en ambos sentidos (y en `BackupMapper`).
6. **Repositorio** — método en la interfaz de `domain/repository` y su `…Impl`.
7. **Caso de uso** — `domain/usecase/item/…UseCase.kt` con la regla (p. ej. `trim()`); regístralo en
   `UseCaseModule` (`factoryOf(::SetItemNoteUseCase)`).
8. **Backup** — añade el campo opcional (con valor por defecto) a `BackupItem` para no invalidar
   archivos antiguos; si el cambio es incompatible, sube `BackupData.CURRENT_VERSION`.
9. **ViewModel** — inyecta el caso de uso y expón un método; añade el dato a `UiState`.
10. **UI** — composable que muestra/edita; textos en `strings.xml` (es y en).
11. **Tests** — caso de uso (con `InMemoryItems`/fakes), mapper y ViewModel si hay lógica.
12. Ejecuta `./gradlew :shared:testAndroidHostTest`.

Si el campo debe sobrevivir a la copia SQLite, no hace falta nada más (copia la tabla entera por
nombre de columna); si añades una **tabla**, ver [Receta C](#receta-c-añadir-una-tabla-nueva).

## Receta B: cambiar el esquema de la base de datos

Room valida el esquema al abrir. **Cualquier cambio en entidades exige**:

1. Subir `version` en `@Database` (`AppDatabase.kt`), p. ej. `10 → 11`.
2. Añadir `MIGRATION_10_11` en `Migrations.kt` con SQL **idéntico** al que Room generaría (consulta
   el JSON anterior y el nuevo en `shared/schemas/…/`, o copia el `CREATE TABLE` del JSON nuevo).
   Convenciones del archivo: `ALTER TABLE ADD COLUMN … NOT NULL DEFAULT …` para columnas simples;
   `CREATE TABLE IF NOT EXISTS` + `CREATE INDEX IF NOT EXISTS` para tablas; si SQLite no puede hacer el
   cambio con `ALTER`, **reconstruir la tabla** (crear `_new`, copiar, `DROP`, `RENAME`, recrear
   índices), como en `MIGRATION_2_3`. Documenta con KDoc qué hace y qué valor reciben las filas
   existentes.
3. Registrarla en `di/DatabaseModule.kt` dentro de `addMigrations(...)`.
4. Compilar (`./gradlew :shared:kspAndroid` o cualquier build): Room genera
   `shared/schemas/…/11.json`. **Commitea ese archivo.**
5. Probar la migración con datos reales: instala la versión anterior, crea datos, actualiza y
   comprueba que todo sigue ahí.
6. Revisar las copias de seguridad (JSON y SQLite) — [Receta C](#receta-c-añadir-una-tabla-nueva).

Nunca edites una migración ya publicada ni los JSON de `schemas/` de versiones anteriores.
No uses `fallbackToDestructiveMigration`.

## Receta C: añadir una tabla nueva

Además de la entidad, DAO y migración, hay **cuatro sitios** que listan tablas y se olvidan fácilmente:

| Sitio | Qué añadir |
|-------|------------|
| `AppDatabase` (`entities = […]`) y su DAO en el `abstract fun xDao()` | Registro en Room. |
| `DatabaseModule` | `single { get<AppDatabase>().xDao() }`. |
| `BackupDao` (`BackupTables`, `getX`, `insertX`, `deleteX`, `getAll`, `replaceAll`, `insertAll`, `isEmpty` si aplica) + `BackupData` + `BackupMapper` | Para el JSON. Respeta el orden: borrar hijos antes que padres, insertar padres antes que hijos. |
| `DatabaseFileRepositoryImpl.TABLES` | Para la importación de archivo SQLite, también en orden padre → hijo. |

Añade además un test en `BackupMapperTest`.

## Receta D: añadir una pantalla

1. **Ruta**: en `navigation/Screen.kt` añade un `@Serializable data class/object` a `Screen`.
2. **Carpeta** `presentation/<pantalla>/` con `XScreen.kt`, `XViewModel.kt` (y `XUiState.kt`,
   `components/` si crece).
3. **ViewModel**: recibe casos de uso (y argumentos de ruta como `val`); expón
   `uiState: StateFlow<XUiState>` con `combine` + `stateIn(..., WhileSubscribed(5_000), …)`.
4. **Registro en Koin** (`ViewModelModule.kt`): sin argumentos ⇒ `viewModelOf(::XViewModel)`; con
   argumentos ⇒ `viewModel { (id: Long) -> XViewModel(id = id, caso = get(), …) }` con parámetros
   **nombrados**.
5. **Pantalla**: `koinViewModel()` / `koinViewModel(parameters = { parametersOf(id) })`; recoge el
   estado con `collectAsStateWithLifecycle()`; pasa estado y lambdas a los hijos.
6. **Navegación**: `composable<Screen.X> { … }` en `AppNavHost.kt` y la lambda que navega hacia ella
   desde la pantalla origen.
7. Textos en los dos idiomas; usa `MaterialTheme.colorScheme` y los componentes de `presentation/common`.
8. `KoinGraphTest` te avisará si falta algo del grafo. Tests de ViewModel con fakes.

## Receta E: añadir un caso de uso

```kotlin
// domain/usecase/item/MiNuevoUseCase.kt
class MiNuevoUseCase(
    private val repository: ItemRepository,
    private val transaction: TransactionRunner   // solo si hay varias escrituras
) {
    suspend operator fun invoke(...) = transaction.run { ... }
}
```
- Una clase, un propósito, KDoc con la regla de negocio.
- Depende de las **interfaces más pequeñas** posibles.
- Regístralo: `factoryOf(::MiNuevoUseCase)` en `UseCaseModule.kt`.
- Test en `commonTest/.../domain/usecase/` usando `InMemoryItems`, `InMemoryCatalog`, `FakeClock`,
  `DirectTransactionRunner`. Si tu caso necesita un método nuevo en la interfaz, impleméntalo también
  en los fakes (si no, los tests no compilan).

## Receta F: añadir un ajuste

Ver [datos y ajustes](07-datos-y-ajustes.md#ajustes).

## Receta G: texto, idioma o paleta

- Texto: añade la clave en `shared/src/commonMain/composeResources/values/strings.xml` y en
  `values-en/strings.xml`. Se accede con `Res.string.<clave>`.
- Idioma nuevo: crear `values-xx/strings.xml`, añadir valor a `AppLanguage` y a la UI de ajustes.
  Revisa `AppLanguage.fromTag` (cualquier tag desconocido → español).
- Paleta: ver [presentación](05-presentacion.md#añadir-una-paleta-nueva).

## Tests

| Qué | Dónde | Cómo |
|-----|-------|------|
| Caso de uso | `commonTest/.../domain/usecase/` | Fakes en memoria de `fakes/`; reloj `FakeClock`; transacción `DirectTransactionRunner`. |
| Función pura de dominio | `commonTest/.../domain/…` | Tests directos (`MealPlanningTest`, `RecipeNeedsTest`, `WeekTest`, `PurchaseRemindersTest`). |
| Mapper | `commonTest/.../data/mapper/` | Ida y vuelta. |
| ViewModel | `commonTest/.../presentation/…` | `kotlinx-coroutines-test` + casos de uso reales sobre fakes. |
| Grafo de DI | `androidHostTest/.../KoinGraphTest` | `verify()` de todos los módulos menos `platformModule`; los tipos que da la plataforma o los argumentos de navegación van en `extraTypes`. |

Estilo: `kotlin.test`, nombres de test descriptivos (los hay con backticks en frases). Los fakes
reproducen el comportamiento reactivo de Room (los Flows vuelven a emitir tras cada cambio), así que
un ViewModel observando un fake se comporta como en producción.

No hay tests de UI (Compose) ni de DAOs con base de datos real: la lógica testeable debe estar en
casos de uso/funciones puras para poder cubrirla en JVM.

## Flujo de Git

- Rama principal: `master`. Rama de integración: **`dev`**. El repo trabaja con ramas cortas:
  - `feature/<nombre>`, `fix/<nombre>`, `refactor/<nombre>` salen de `dev`.
  - Se integran en `dev` con *merge* (a veces vía PR en GitHub: `juanitocaminante1989/ListaDeLaCompra`).
- Los mensajes de commit están en **español**, en modo imperativo/descriptivo, una idea por commit
  (ej.: "Contar como faltantes los ingredientes no comprados en el listado de recetas").
- Commits pequeños y atómicos. Si el cambio toca el esquema, el commit incluye el JSON nuevo de
  `shared/schemas`.

## Lista de comprobación antes de un PR

- [ ] `./gradlew :shared:testAndroidHostTest` en verde.
- [ ] `./gradlew :app:assembleDebug` compila.
- [ ] Si tocaste `commonMain` o `iosMain`: compila el target iOS
      (`./gradlew :shared:compileKotlinIosSimulatorArm64`).
- [ ] Capas respetadas (nada de repositorios en ViewModels; nada de Room en `domain`).
- [ ] Reglas de negocio con test.
- [ ] Textos en español **e** inglés.
- [ ] Esquema cambiado ⇒ versión, migración, registro en `DatabaseModule`, JSON de `schemas/`
      commiteado, copias (JSON y SQLite) revisadas.
- [ ] Si añadiste una dependencia: en `gradle/libs.versions.toml` (versión fijada, sin `+`).
- [ ] Probado a mano en tema claro y oscuro y, si es visual, con otra paleta.
- [ ] KDoc **en inglés** en toda clase, interfaz, objeto y función pública nueva (y en las clases privadas de apoyo), explicando la **intención**, no repitiendo el nombre; así está documentado todo el código.

## Dependencias

Todas las versiones en `gradle/libs.versions.toml` (catálogo). Para subir una: cambia la versión,
sincroniza y ejecuta tests. Cuidado con el acoplamiento entre **Kotlin**, **KSP**, **Compose
Multiplatform** y **Room**: suben juntos. `RepositoriesMode.FAIL_ON_PROJECT_REPOS`: los repositorios
solo se declaran en `settings.gradle.kts`.
