# 2. Arquitectura

> Las **reglas** (qué puede depender de qué, dónde va cada cosa, por qué existen casos de uso
> "pasarela") están en [`ARCHITECTURE.md`](../ARCHITECTURE.md). Este documento añade el **mapa**: cómo
> están organizados los módulos y paquetes, y cómo viaja un dato de la base de datos a la pantalla y
> de vuelta.

## Módulos Gradle

| Módulo    | Plugin                                   | Contenido |
|-----------|------------------------------------------|-----------|
| `:shared` | `kotlin.multiplatform` + `com.android.kotlin.multiplatform.library` | Todo el código. Targets: Android, `iosX64`, `iosArm64`, `iosSimulatorArm64`. Se publica a iOS como framework estático `Shared`. |
| `:app`    | `com.android.application`                | `Application`, `MainActivity`, manifest, iconos, tema de arranque XML. Depende de `:shared`. |
| `iosApp/` | Xcode (no es módulo Gradle)              | `iOSApp.swift` (arranca Koin) y `ContentView.swift` (aloja `MainViewController` de Compose). |

Por qué `:app` es casi vacío: así el código compartido puede ser una *library* KMP, y cada
plataforma conserva su punto de entrada nativo.

### Source sets de `:shared`

```
commonMain     → todo lo común (dominio, datos, presentación, DI, recursos)
 ├─ androidMain  → `actual` de Android + Worker/Notificaciones/TTS/pickers
 └─ iosMain      → `actual` de iOS + MainViewController, TTS y pickers de iOS
commonTest     → tests comunes
androidHostTest→ tests que usan reflexión de JVM (Koin verify)
```

Mecanismo para código dependiente de plataforma: `expect`/`actual` (funciones composables como
`rememberJsonFileSaver`, `rememberTextReader`; objetos como `platformModule`, `temporaryFilePath`) o
**interfaces en común con implementación por plataforma inyectada vía Koin** (`AppLocaleStore`,
`ReminderScheduler`). Ver [plataformas](06-plataformas.md).

## Capas dentro de `commonMain`

Ruta base: `shared/src/commonMain/kotlin/com/example/listadelacompra/`

```
presentation  ──►  domain  ◄──  data
```

### `domain/` — qué hace la app (Kotlin puro)

| Paquete           | Contenido |
|-------------------|-----------|
| `model/`          | Modelos inmutables: `ShoppingList`, `Item`, `ShoppingItem`, `Category`, `Supermarket`, `Purchase`, `Recipe`, `RecipeIngredient`, `MealPlanEntry`, `RecurringMeal`, enums (`ItemUnit`, `MealType`, `ThemeMode`, `ThemePalette`, `ViewMode`, `AppLanguage`), `PurchaseReminder`/`NotificationSettings`. |
| `repository/`     | **Interfaces** (puertos). Pequeñas y de una sola responsabilidad. Incluye `TransactionRunner`. |
| `usecase/`        | Un caso de uso por clase, agrupados por área: `item`, `list`, `category`, `supermarket`, `recipe`, `mealplan`, `reminder`, `settings`, `backup`. Se invocan con `operator fun invoke`. |
| `item/`, `recipe/`, `reminder/` | **Funciones puras** de reglas que no encajan en un solo caso de uso: `withSharedBoughtState`, `mealPlanBetween`, `ingredientNeeds`, `purchaseReminders`, `Week.kt`… |

### `data/` — cómo se guarda

| Paquete        | Contenido |
|----------------|-----------|
| `local/`       | `AppDatabase` (Room), `Migrations.kt`, `Converters`, `SettingsDataStore`, `RoomTransactionRunner`, `AppLocaleStore` (interfaz), `TemporaryFiles` (expect). |
| `local/entity/`| Entidades Room (una por tabla). |
| `local/dao/`   | DAOs. Solo consultas/escrituras; ninguna decisión de negocio. |
| `mapper/`      | Entidad ⇄ modelo de dominio, y entidad ⇄ DTO de backup. |
| `repository/`  | `*RepositoryImpl`: implementan las interfaces de dominio usando DAOs/DataStore. |
| `backup/`      | `BackupData` y DTOs `@Serializable` del JSON de exportación. |
| `reminder/` (en `androidMain`/`iosMain`) | `ReminderScheduler` por plataforma. |

### `presentation/` — cómo se ve

Una carpeta por pantalla (`lists`, `detail`, `itemdetail`, `items`, `categories`, `supermarkets`,
`recipes`, `recipedetail`, `recipeeditor`, `mealplan`, `missing`, `settings`, `catalog`), más
`navigation/` y `common/` (componentes y lógica de UI compartida). Cada pantalla suele tener
`XScreen.kt`, `XViewModel.kt`, y a veces `XUiState.kt` y `components/`. Detalle en
[presentación](05-presentacion.md).

### `di/` — ensamblado

Único sitio que conoce las implementaciones. Ver [abajo](#inyección-de-dependencias-koin).

### `ui/theme/`

`Color.kt` (paletas), `Theme.kt` (`ListaDelaCompraTheme`, formas), `Type.kt` (tipografía Manrope).

## Inyección de dependencias (Koin)

`initKoin()` (`di/AppModule.kt`) arranca Koin con estos módulos, en orden:

| Módulo             | Fichero            | Qué registra |
|--------------------|--------------------|--------------|
| `platformModule`   | `PlatformModule.{android,ios}.kt` | `RoomDatabase.Builder`, `DataStore<Preferences>`, `AppLocaleStore`, `ReminderScheduler` (+ `ReminderNotifier` en Android). `expect val` con `actual` por plataforma. |
| `clockModule`      | `AppModule.kt`     | `Clock` → `Clock.System`. **Único sitio** donde se lee la hora real. |
| `databaseModule`   | `DatabaseModule.kt`| Construye `AppDatabase` (migraciones 1→10, `BundledSQLiteDriver`, `Dispatchers.IO`), los DAOs y `SettingsDataStore`. |
| `repositoryModule` | `RepositoryModule.kt` | `singleOf(::XRepositoryImpl) { bind<X>() }`. `SettingsRepositoryImpl` hace `bind` de cinco interfaces. |
| `useCaseModule`    | `UseCaseModule.kt` | `factoryOf(::XUseCase)` para cada caso de uso. `LoadInitialDataUseCase` se construye a mano porque recibe un lambda que lee el recurso JSON. |
| `viewModelModule`  | `ViewModelModule.kt` | `viewModelOf(::X)` para ViewModels sin argumentos; `viewModel { (id: Long) -> … }` con parámetros nombrados para los que reciben argumentos de navegación. |

Arranque:
- **Android**: `ListaDelaCompraApp.onCreate()` → `initKoin { androidLogger(); androidContext(this) }`.
- **iOS**: `iOSApp.init()` → `MainViewControllerKt.startKoin()` → `initKoin()`.

Las pantallas obtienen su ViewModel con `koinViewModel()` o, con argumentos de navegación, `koinViewModel(parameters = { parametersOf(listId) })`.

## Flujo de datos de extremo a extremo

Ejemplo real: **marcar un elemento como comprado** en el detalle de una lista.

```
ShoppingListDetailScreen            viewModel.toggleChecked(id, true)
        │
ShoppingListDetailViewModel         viewModelScope.launch { toggleShoppingItemChecked(listId, itemId, true) }
        │
ToggleShoppingItemCheckedUseCase    transaction.run {
        │                              ¿ya comprado en otra lista? → no registra compra
        │                              itemRepository.addPurchase(...)         ← historial
        │                              shoppingItemRepository.setShoppingItemChecked(...)
        │                           }
ItemRepositoryImpl / ShoppingItemRepositoryImpl  → DAO (Room)  → SQLite
        │
Room invalida las tablas tocadas → los Flow de consulta emiten de nuevo
        │
getShoppingItems(listId): Flow<List<ShoppingItem>>   (repositorio → caso de uso)
        │
ShoppingListDetailViewModel.uiState (combine + stateIn)
        │
collectAsStateWithLifecycle() → recomposición
```

Principios que se derivan:

1. **La UI nunca escribe estado local de datos**: llama al ViewModel, que llama a un caso de uso, que
   escribe en la BD. La UI se actualiza porque *observa* la BD (Flows de Room). No hay actualizaciones
   optimistas.
2. **Una operación = una transacción** cuando toca varias escrituras (`TransactionRunner`), para que
   falle entera o se guarde entera.
3. **Los ViewModels combinan Flows** de varios casos de uso en un único `uiState: StateFlow<…>` con
   `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), inicial)`.
4. **El tiempo se inyecta** (`Clock`); en tests se usa `FakeClock`.

## Ciclo de vida de la app

1. `Application`/`iOSApp` arranca Koin.
2. `App()` (raíz Compose, `shared/.../App.kt`) obtiene `AppViewModel`, que:
   - expone `themeMode` y `themePalette` como `StateFlow` (con valores iniciales `DARK`/`NIGHT`);
   - al construirse lanza `LoadInitialDataUseCase` (datos de ejemplo, una sola vez) y
     `SyncReminderScheduleUseCase` (alinea WorkManager con el ajuste guardado).
3. `App()` envuelve todo en `ListaDelaCompraTheme` y en `key(language)`: **un cambio de idioma
   recompone toda la UI** pero conserva la pila de navegación (el `NavController` se crea fuera del
   `key`).
4. `AppNavHost` muestra `CatalogScreen` (inicio).
5. En Android, `MainActivity` además refleja el tema in-app en `UiModeManager` (API 31+) para que la
   ventana de arranque del siguiente lanzamiento coincida con el tema elegido.
