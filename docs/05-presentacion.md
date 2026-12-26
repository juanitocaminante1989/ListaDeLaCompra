# 5. Presentación (UI)

Toda la UI es **Compose Multiplatform + Material 3** en `shared/src/commonMain/.../presentation/`.
Android e iOS ejecutan exactamente el mismo código de pantallas.

## Mapa de pantallas

```
CatalogScreen  (inicio, barra inferior flotante "FloatingDock")
 ├─ Pestaña LISTAS        → ShoppingListsTab ──► ShoppingListDetailScreen ──► ItemDetailScreen
 ├─ Pestaña DIETA         → MealPlanTab ───────► RecipeDetailScreen  /  MissingIngredientsScreen
 ├─ Pestaña RECETAS       → RecipesTab ────────► RecipeDetailScreen ──► RecipeEditorScreen
 └─ Pestaña ELEMENTOS     → AllItemsTab   ┐ secciones de la misma pestaña
                          → CategoriesTab │ (ItemSectionTabs: Elementos | Categorías | Supermercados)
                          → SupermarketsTab┘
Menú lateral (drawer) ────► RestockScreen ("Por reponer") ──► ItemDetailScreen
                      ├────► PurchaseRecordsScreen ──► ItemPurchasesScreen
                      └────► SettingsScreen
```

- La barra inferior tiene 4 pestañas (`CatalogTab` con `inBottomBar = true`: LISTS, MEAL_PLAN, RECIPES,
  ITEMS) y un **botón central de crear** que crea lo que muestre la pestaña actual (lista, receta,
  elemento, categoría, supermercado, entrada de dieta). `CATEGORIES` y `SUPERMARKETS` son secciones de
  la pestaña ITEMS (`barTab` las agrupa).
- Cada pestaña recibe `creating` + `onCreatingHandled` para abrir su propia hoja de creación cuando se
  pulsa el botón central.
- `rememberSaveable` conserva la pestaña seleccionada; `initialTab` permite abrir otra al navegar.

## Navegación

`presentation/navigation/`

- `Screen.kt`: `sealed interface Screen` con rutas `@Serializable` **type-safe**:

  | Ruta | Argumentos |
  |------|------------|
  | `Catalog` | `tab: String` (nombre de `CatalogTab`, def. `LISTS`) |
  | `ShoppingListDetail` | `listId: Long`, `listName: String` |
  | `ItemDetail` | `listId: Long?` (null = desde la pestaña Elementos), `itemId: Long` |
  | `Settings` | — |
  | `Restock` | — |
  | `RecipeDetail` | `recipeId: Long` |
  | `RecipeEditor` | `recipeId: Long = 0` (0 = crear) |
  | `MissingIngredients` | `weekStart: Long` (días desde 1970-01-01 del lunes) |

- `AppNavHost.kt`: un `NavHost` con `composable<Screen.X>`. Las pantallas **reciben lambdas de
  navegación** (`onBackClick`, `onItemClick`…); nunca el `NavController`.
- Las fechas viajan como `Long` (epoch days) porque `LocalDate` no es un argumento nativo de ruta; se
  reconstruye con `LocalDate.fromEpochDays`.

## Patrón de cada pantalla

```kotlin
@Composable
fun XScreen(
    id: Long,
    onBackClick: () -> Unit,
    viewModel: XViewModel = koinViewModel(parameters = { parametersOf(id) })
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // …Composables hijos reciben `uiState` y lambdas (viewModel::onAlgo)
}
```

Reglas (ver [ARCHITECTURE.md](../ARCHITECTURE.md)):

1. **Solo la pantalla raíz obtiene el ViewModel.** Los hijos reciben estado y lambdas.
2. El ViewModel expone **un único `uiState: StateFlow<XUiState>`** (data class inmutable) construido
   con `combine(...)` de casos de uso + `stateIn(viewModelScope, WhileSubscribed(5_000), inicial)`.
3. Los eventos de la UI son **métodos del ViewModel** que lanzan casos de uso en `viewModelScope`.
4. El ViewModel **no** conoce repositorios ni DAOs, solo casos de uso.
5. Estado puramente visual (hoja abierta, texto a medio escribir) puede vivir en el composable con
   `remember`; el que debe sobrevivir a rotación/proceso, con `rememberSaveable` o en el ViewModel.

### Pantallas y sus ViewModels

| Pantalla (carpeta) | ViewModel | Qué hace |
|---|---|---|
| `lists/ShoppingListsScreen` | `ShoppingListsViewModel` | Listas con progreso, lista destacada/fijada, orden por nombre o fecha de creación (`NameDateSort`, las completadas siempre aparte), crear/renombrar/borrar. |
| `detail/ShoppingListDetailScreen` | `ShoppingListDetailViewModel(listId)` | Elementos de una lista: búsqueda, orden, filtro comprado/pendiente, filtros por categoría y supermercado, vista plana o agrupada por categoría (grupos plegables que se abren al buscar), añadir/editar/marcar/quitar. |
| `itemdetail/ItemDetailScreen` | `ItemDetailViewModel(listId?, itemId)` | Detalle: datos, listas y supermercados del elemento, historial de compras, previsión de próxima compra, valor nutricional. **La misma pantalla** desde una lista y desde la pestaña Elementos: con lista muestra y edita la cantidad y permite quitarlo de esa lista; sin lista (`listId` null; en Koin llega como `NO_LIST` = 0) edita también sus supermercados y permite borrarlo. |
| `items/AllItemsScreen` | `AllItemsViewModel` | Catálogo de todos los elementos con filtros y orden (`NameDateSort`); crear y borrar. Pulsar un elemento abre su `ItemDetailScreen` (sin lista). |
| `categories/` | `CategoriesViewModel` | CRUD de categorías. |
| `supermarkets/` | `SupermarketsViewModel` | CRUD de supermercados y sus elementos (agrupados por categoría); el nombre se edita en la propia pantalla. |
| `recipes/RecipesScreen` | `RecipesViewModel` | Listado de recetas, filtro, búsqueda, receta de hoy destacada. |
| `recipedetail/RecipeDetailScreen` | `RecipeDetailViewModel(recipeId)` | Ingredientes vs. la lista propia de la receta (o la de referencia de la dieta si aún no tiene; elegir otra solo cambia la de esa receta), añadir faltantes, lista de la receta, pasos, **lectura en voz alta**, planificar en la dieta, borrar, **valor nutricional** de la receta en barras o tarta. |
| `recipeeditor/RecipeEditorScreen` | `RecipeEditorViewModel(recipeId)` | Crear/editar receta (ingredientes nuevos o existentes). Al guardar pregunta si quitar de la dieta lo ya planificado. En los ingredientes que solo se parecen a un elemento pregunta «¿«X» es «Y»?». |
| `mealplan/MealPlanScreen` | `MealPlanViewModel` | Semana (lunes–domingo), navegación entre semanas, añadir recetas por comida (`AddRecipesSheet`), repetir semanalmente, quitar/detener. |
| `missing/MissingIngredientsScreen` | `MissingIngredientsViewModel(weekStart)` | Necesidades de la semana por estado (faltan / en lista / comprado), vista por receta o por ingrediente, añadir los faltantes a la lista de referencia (se pueden desmarcar). |
| `settings/SettingsScreen` | `SettingsViewModel` | Tema, paleta, idioma, recordatorios, exportar/importar JSON y SQLite. |
| `restock/RestockScreen` | `RestockViewModel` | "Por reponer", desde el menú lateral: los 10 elementos que antes toca volver a comprar (mismo cálculo que los recordatorios, aunque estén desactivados), con días restantes, los vencidos marcados como "Atrasado" y las listas donde ya están pendientes; los marcados como comprados en alguna lista van al final como "Comprado", nunca "Atrasado". Orden (`RestockSort`): más cerca de reponer (por defecto) o nombre A–Z/Z–A, siempre con los comprados al final y sobre los mismos 10; solo mientras la pantalla está abierta. Pulsar uno abre su `ItemDetailScreen` (sin lista). |
| `purchases/PurchaseRecordsScreen` | `PurchaseRecordsViewModel` | Elementos con registros de compra, con nº de compras y la última; orden (`PurchaseRecordsSort`) por nombre A–Z/Z–A o por más/menos compras (empates por nombre), solo mientras la pantalla está abierta. Se abre desde el menú lateral. |
| `purchases/ItemPurchasesScreen` | `ItemPurchasesViewModel(itemId)` | Registros de compra de un elemento; borrar uno a uno o todos. |
| (raíz) `AppViewModel` | — | Tema/paleta/idioma globales; tareas de arranque. |

### Componentes comunes — `presentation/common/`
`AppSheet`, `ConfirmSheet`, `TextFieldSheet` (hojas inferiores), `Chips`, `SegmentedTabs`,
`ProgressRing`, `ListRow`, `ScreenComponents`, `CategoryFilter`/`SupermarketFilter` (modelos de
filtro), `SortOrder`, `NameDateSort` (orden por nombre/fecha y `SortMenuButton`, que también acepta otras opciones de orden), `RecipeUi`, y las abstracciones de plataforma `FilePickers`,
`NotificationPermission`, `TextReader` (ver [plataformas](06-plataformas.md)).
Antes de crear un componente nuevo, busca aquí uno reutilizable.

## Tema (`ui/theme/`)

- `ThemeMode`: `LIGHT` / `DARK`. **Por defecto oscuro.**
- `ThemePalette`: `MARKET` ("Mercado": crema, verde bosque y terracota), `CITRUS`, `TIDE`, `PLUM`,
  `SLATE`, `NIGHT` (**por defecto**, estilo "Nocturno"). Cada una tiene versión clara y oscura
  (`MarketLight`, `MarketDark`, …) en `Color.kt`.
- `Theme.kt` convierte `PaletteColors` en un `ColorScheme` de Material 3 (`toColorScheme`), precalcula
  los 12 esquemas (`schemes`) y expone `colorSchemeFor(palette, dark)` (también lo usa Ajustes para
  previsualizar cada paleta). **Usa siempre `MaterialTheme.colorScheme`**, no colores sueltos, para
  que todas las paletas funcionen.
- Formas redondeadas: chips/botones 14 dp, tarjetas 20–24 dp, hojas 30 dp.
- Tipografía **Manrope** (5 pesos en `composeResources/font/`), sin cursiva; títulos en ExtraBold.
  (Historial: pasó por Roboto; el código actual es Manrope.)

### Añadir una paleta nueva
1. Añade el valor al enum `ThemePalette` (`domain/model`).
2. En `Color.kt` crea `XLight` y `XDark` (`PaletteColors`).
3. Añádela al `when` de `Theme.kt`.
4. Añade su nombre en `strings.xml` (es y en) y asegúrate de que Ajustes la lista.
Los datos guardados usan el `name` del enum; si no existe, se cae a `NIGHT`.

## Textos e idiomas

- Recursos de Compose Multiplatform: `shared/src/commonMain/composeResources/values/strings.xml`
  (**español, idioma base**) y `values-en/strings.xml` (inglés). Hay ≈ 340 cadenas.
- Uso: `stringResource(Res.string.clave)` en composables; `getString(Res.string.clave)` (suspend) fuera.
  Plurales con `Res.plurals`. El paquete generado es `com.example.listadelacompra.resources`.
- **Cada cadena nueva va en los dos archivos.**
- Idiomas soportados: `AppLanguage.SPANISH ("es")` y `ENGLISH ("en")`; cualquier otro cae a español.
- Cambiar el idioma en Ajustes lo guarda **en la plataforma** (ver [plataformas](06-plataformas.md#idioma))
  y `App()` recompone todo con `key(language)`.
- Además `app/src/main/res/values{,-en}/strings.xml` tienen `app_name` para el lanzador de Android.

## Insets, teclado y modo edge-to-edge
`MainActivity` llama a `enableEdgeToEdge()` y el manifest usa `adjustResize`. En iOS el contenedor
SwiftUI usa `.ignoresSafeArea()`: **Compose gestiona los insets** (barra de estado, teclado) en ambas
plataformas.

## Convenciones de código de UI observables en el repo
- Archivos con KDoc breve explicando la intención de cada clase/función pública.
- Un fichero `XUiState.kt` aparte cuando el estado es grande (`ShoppingListDetailUiState`).
- Lógica de UI que varias pantallas comparten ⇒ clase **pura** en `presentation/common` con test
  (`ItemFilterOptions`).
- Los ViewModels de detalle reciben el id por constructor y se registran en
  `ViewModelModule.kt` con parámetros **nombrados** (dos `Long` seguidos se confundirían por posición).
