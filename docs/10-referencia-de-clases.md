# 10. Referencia de clases

Inventario **archivo por archivo** de todo el código fuente: qué contiene cada archivo, qué hace cada clase/interfaz/objeto, sus campos, métodos públicos y firmas. Las rutas son relativas a `shared/src/commonMain/kotlin/com/example/listadelacompra/` salvo que se indique `androidMain`, `iosMain`, `app/` o tests.

> Los campos, firmas, nombres de tabla y métodos se han extraído automáticamente del código; las descripciones están escritas a mano. Si añades o renombras una clase, actualiza este documento (ver el final del documento).

**Índice**: [Arranque](#arranque-y-puntos-de-entrada) · [Dominio](#dominio) · [Datos](#datos) · [DI](#di-inyección-de-dependencias) · [Presentación](#presentación) · [Tema](#tema) · [Específico de plataforma](#específico-de-plataforma) · [Tests](#tests)


---

## Arranque y puntos de entrada

Cómo arranca cada plataforma (ver [arquitectura](02-arquitectura.md#ciclo-de-vida-de-la-app)).


#### `app/src/main/java/com/example/listadelacompra/ListaDelaCompraApp.kt`

- **`ListaDelaCompraApp`** (class) — `Application` de Android. En `onCreate` arranca Koin con el contexto y el logger de Android.

#### `app/src/main/java/com/example/listadelacompra/MainActivity.kt`

- **`MainActivity`** (class) — Única actividad. Activa edge-to-edge, hospeda `App()` y refleja el tema elegido en `UiModeManager` (API 31+) para la ventana de arranque.

#### `App.kt`

Composable raíz `App(onDarkThemeChange, viewModel)`: tema, paleta, `key(language)` y `AppNavHost`. Lo hospedan `MainActivity` (Android) y `MainViewController` (iOS).


#### `AppViewModel.kt`

- **`AppViewModel`** (class) — ViewModel raíz: expone tema y paleta como `StateFlow`, el idioma, y lanza al construirse la carga de datos iniciales y la sincronización de recordatorios.
  - Métodos públicos: `language`

- `iosApp/iosApp/iOSApp.swift` — `@main struct iOSApp`: en `init()` llama a `MainViewControllerKt.startKoin()`.
- `iosApp/iosApp/ContentView.swift` — `ComposeView` (`UIViewControllerRepresentable`) que devuelve `MainViewController()`, y `ContentView` que lo muestra con `.ignoresSafeArea()`.
- `iosMain/kotlin/com/example/listadelacompra/MainViewController.kt` — funciones `startKoin()` (llama a `initKoin()`), `MainViewController()` (`ComposeUIViewController { App(...) }`) y `applyInterfaceStyle(dark)` (fija `overrideUserInterfaceStyle` en las ventanas).

---

## Dominio

Kotlin puro; no depende de Room, Compose ni Android. Ver [reglas de negocio](04-dominio-y-reglas.md).

### Modelos (`domain/model/`)


#### `domain/model/AppLanguage.kt`

- **`AppLanguage`** (enum) — Idiomas soportados (`es`, `en`); `fromTag` cae a español.
  - Valores: `SPANISH`, `ENGLISH`

#### `domain/model/Category.kt`

- **`Category`** (data class) — Categoría de elementos.
  - Campos: `id: Long`, `name: String`

#### `domain/model/Item.kt`

- **`Item`** (data class) — Elemento del catálogo, con las listas y supermercados en los que está.
  - Campos: `id: Long`, `name: String`, `unit: ItemUnit`, `categoryId: Long?`, `listIds: Set<Long>`, `supermarketIds: Set<Long>`, `createdAt: Long`

#### `domain/model/ItemUnit.kt`

- **`ItemUnit`** (enum) — Unidad de medida: unidades, gramos, kilogramos, paquetes.
  - Valores: `UNITS`, `GRAMS`, `KILOGRAMS`, `PACKS`

#### `domain/model/MealPlan.kt`

- **`MealType`** (enum) — Comidas del día en orden: desayuno, comida, merienda, cena.
  - Valores: `BREAKFAST`, `LUNCH`, `SNACK`, `DINNER`
- **`MealPlanEntry`** (data class) — Receta planificada para una comida de un día; puede venir de una repetición semanal (`recurringId`).
  - Campos: `id: Long`, `date: LocalDate`, `meal: MealType`, `recipeId: Long`, `recurringId: Long?`
- **`UpcomingPlan`** (data class) — Cuánto está planificada una receta a partir de un día (días puntuales y si se repite).
  - Campos: `days: Int`, `repeatsWeekly: Boolean`
- **`RecurringMeal`** (data class) — Receta repetida cada semana en un día/comida, con inicio, fin opcional y fechas omitidas.
  - Campos: `id: Long`, `dayOfWeek: DayOfWeek`, `meal: MealType`, `recipeId: Long`, `startDate: LocalDate`, `endDate: LocalDate?`, `skippedDates: Set<LocalDate>`

#### `domain/model/Purchase.kt`

- **`Purchase`** (data class) — Registro de una compra de un elemento (lista puede ser nula si se borró).
  - Campos: `id: Long`, `itemId: Long`, `listId: Long?`, `purchasedAt: Long`

#### `domain/model/PurchaseReminder.kt`

- **`PurchaseReminder`** (data class) — Aviso calculado: cada cuánto se compra un elemento y cuándo vence el próximo.
  - Campos: `itemId: Long`, `itemName: String`, `lastPurchaseAt: Long`, `intervalMillis: Long`, `dueAt: Long`
- **`NotificationSettings`** (data class) — Ajustes de recordatorios (activados, nº de compras a considerar: 2–50, def. 5).
  - Campos: `enabled: Boolean`, `purchaseCount: Int`

#### `domain/model/RestockItem.kt`

- **`RestockItem`** (data class) — Elemento que pronto toca volver a comprar y listas donde sigue pendiente.
  - Campos: `reminder: PurchaseReminder`, `pendingListIds: Set<Long>`, `isBought: Boolean`

#### `domain/model/Recipe.kt`

- **`Recipe`** (data class) — Receta con ingredientes, preparación en texto libre, minutos y lista asociada.
  - Campos: `id: Long`, `name: String`, `instructions: String`, `prepMinutes: Int?`, `servings: Int`, `ingredients: List<RecipeIngredient>`, `listId: Long?`
- **`RecipeIngredient`** (data class) — Ingrediente de una receta (elemento + cantidad + unidad).
  - Campos: `itemId: Long`, `name: String`, `quantity: Int`, `unit: ItemUnit`, `categoryId: Long?`
- **`RecipeIngredientInput`** (data class) — Ingrediente tal como se teclea al crear/editar una receta (puede ser un elemento aún inexistente).
  - Campos: `itemId: Long?`, `name: String`, `quantity: Int`, `unit: ItemUnit`, `categoryId: Long?`, `supermarketIds: Set<Long>`

#### `domain/model/ShoppingItem.kt`

- **`ShoppingItem`** (data class) — Elemento tal como aparece en una lista (cantidad y estado de comprado propios de la lista).
  - Campos: `id: Long`, `listId: Long`, `name: String`, `quantity: Int`, `unit: ItemUnit`, `isChecked: Boolean`, `categoryId: Long?`, `createdAt: Long`

#### `domain/model/ShoppingList.kt`

- **`ShoppingList`** (data class) — Lista de la compra.
  - Campos: `id: Long`, `name: String`, `createdAt: Long`

#### `domain/model/Supermarket.kt`

- **`Supermarket`** (data class) — Supermercado y los elementos que se pueden comprar en él.
  - Campos: `id: Long`, `name: String`, `itemIds: Set<Long>`

#### `domain/model/ThemeMode.kt`

- **`ThemeMode`** (enum) — Claro u oscuro.
  - Valores: `LIGHT`, `DARK`

#### `domain/model/ThemePalette.kt`

- **`ThemePalette`** (enum) — Paletas de color (MARKET, CITRUS, TIDE, PLUM, SLATE, NIGHT); cada una con versión clara y oscura.
  - Valores: `MARKET`, `CITRUS`, `TIDE`, `PLUM`, `SLATE`, `NIGHT`

#### `domain/model/ViewMode.kt`

- **`ViewMode`** (enum) — Vista de elementos: plana o agrupada por categoría.
  - Valores: `FLAT`, `BY_CATEGORY`

### Repositorios — puertos (`domain/repository/`)


#### `domain/repository/AppearanceSettingsRepository.kt`

- **`AppearanceSettingsRepository`** (interface) — Tema, paleta, vista de elementos e idioma.
  - Operaciones:
    - `fun getThemeMode(): Flow<ThemeMode>`
    - `suspend fun setThemeMode(themeMode: ThemeMode)`
    - `fun getThemePalette(): Flow<ThemePalette>`
    - `suspend fun setThemePalette(palette: ThemePalette)`
    - `fun getItemsViewMode(): Flow<ViewMode>`
    - `suspend fun setItemsViewMode(viewMode: ViewMode)`
    - `fun getLanguage(): StateFlow<AppLanguage>`
    - `fun setLanguage(language: AppLanguage)`

#### `domain/repository/BackupRepository.kt`

- **`BackupRepository`** (interface) — Exportar/importar todos los datos como JSON.
  - Operaciones:
    - `suspend fun exportData(): String`
    - `suspend fun importData(content: String)`
    - `suspend fun importDataIfEmpty(content: String): Boolean`

#### `domain/repository/CategoryRepository.kt`

- **`CategoryRepository`** (interface) — CRUD de categorías.
  - Operaciones:
    - `fun getCategories(): Flow<List<Category>>`
    - `suspend fun createCategory(name: String): Long`
    - `suspend fun renameCategory(id: Long, name: String)`
    - `suspend fun deleteCategory(id: Long)`

#### `domain/repository/DatabaseFileRepository.kt`

- **`DatabaseFileRepository`** (interface) — Exportar/importar la BD como archivo SQLite.
  - Operaciones:
    - `suspend fun exportDatabase(fileName: String): String`
    - `suspend fun importDatabase(path: String)`

#### `domain/repository/InitialDataRepository.kt`

- **`InitialDataRepository`** (interface) — Marca de "datos iniciales ya tratados".
  - Operaciones:
    - `suspend fun isInitialDataLoaded(): Boolean`
    - `suspend fun setInitialDataLoaded()`

#### `domain/repository/ItemRepository.kt`

- **`ItemRepository`** (interface) — Elementos del catálogo y su historial de compras.
  - Operaciones:
    - `fun getItems(): Flow<List<Item>>`
    - `suspend fun findItemIdsByName(name: String): List<Long>`
    - `fun getPurchases(itemId: Long): Flow<List<Purchase>>`
    - `suspend fun getAllPurchases(): List<Purchase>`
    - `suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long)`
    - `suspend fun deletePurchase(id: Long)`
    - `suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>): Long`
    - `suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)`
    - `suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?)`
    - `suspend fun setItemUnit(id: Long, unit: ItemUnit)`
    - `suspend fun deleteItem(id: Long)`

#### `domain/repository/ListSettingsRepository.kt`

- **`ListSettingsRepository`** (interface) — Lista fijada.
  - Operaciones:
    - `fun getPinnedListId(): Flow<Long?>`
    - `suspend fun setPinnedListId(id: Long?)`

#### `domain/repository/MealPlanRepository.kt`

- **`MealPlanRepository`** (interface) — Dieta semanal: consultar, añadir, quitar, repeticiones.
  - Operaciones:
    - `fun getEntries(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>>`
    - `suspend fun addEntries(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean)`
    - `suspend fun removeEntry(entry: MealPlanEntry)`
    - `suspend fun getRecurringStart(recurringId: Long): LocalDate?`
    - `suspend fun endRecurring(recurringId: Long, lastDate: LocalDate)`
    - `suspend fun deleteRecurring(recurringId: Long)`
    - `suspend fun countEntriesFrom(recipeId: Long, from: LocalDate): Int`
    - `suspend fun deleteEntriesFrom(recipeId: Long, from: LocalDate)`
    - `suspend fun getRecurringIdsFrom(recipeId: Long, from: LocalDate): List<Long>`

#### `domain/repository/RecipeRepository.kt`

- **`RecipeRepository`** (interface) — Recetas: listar, guardar, asociar lista, borrar.
  - Operaciones:
    - `fun getRecipes(): Flow<List<Recipe>>`
    - `suspend fun saveRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?, servings: Int, ingredients: Map<Long, Int>): Long`
    - `suspend fun setRecipeList(recipeId: Long, listId: Long)`
    - `suspend fun deleteRecipe(id: Long)`

#### `domain/repository/RecipeSettingsRepository.kt`

- **`RecipeSettingsRepository`** (interface) — Lista de referencia para comparar ingredientes.
  - Operaciones:
    - `fun getReferenceListId(): Flow<Long?>`
    - `suspend fun setReferenceListId(id: Long)`

#### `domain/repository/ReminderSettingsRepository.kt`

- **`ReminderSettingsRepository`** (interface) — Ajustes de recordatorios y claves de los ya notificados.
  - Operaciones:
    - `fun getNotificationSettings(): Flow<NotificationSettings>`
    - `suspend fun setNotificationsEnabled(enabled: Boolean)`
    - `suspend fun setNotificationPurchaseCount(count: Int)`
    - `suspend fun getNotifiedReminders(): Set<String>`
    - `suspend fun setNotifiedReminders(keys: Set<String>)`

#### `domain/repository/ShoppingItemRepository.kt`

- **`ShoppingItemRepository`** (interface) — Elementos como miembros de listas (cantidad, comprado).
  - Operaciones:
    - `fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>>`
    - `fun getAllShoppingItems(): Flow<List<ShoppingItem>>`
    - `suspend fun getCheckedStates(listId: Long): Map<Long, Boolean>`
    - `suspend fun addItemsToList(listId: Long, quantities: Map<Long, Int>)`
    - `suspend fun updateShoppingItem(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?)`
    - `suspend fun setShoppingItemChecked(listId: Long, itemId: Long, isChecked: Boolean)`
    - `suspend fun setAllShoppingItemsChecked(listId: Long, isChecked: Boolean)`
    - `suspend fun setUnboughtInAllLists(itemIds: Collection<Long>)`
    - `suspend fun removeShoppingItem(listId: Long, itemId: Long)`

#### `domain/repository/ShoppingListRepository.kt`

- **`ShoppingListRepository`** (interface) — CRUD de listas.
  - Operaciones:
    - `fun getShoppingLists(): Flow<List<ShoppingList>>`
    - `suspend fun createShoppingList(name: String): Long`
    - `suspend fun renameShoppingList(id: Long, name: String)`
    - `suspend fun deleteShoppingList(id: Long)`

#### `domain/repository/SupermarketRepository.kt`

- **`SupermarketRepository`** (interface) — CRUD de supermercados y de sus elementos.
  - Operaciones:
    - `fun getSupermarkets(): Flow<List<Supermarket>>`
    - `suspend fun createSupermarket(name: String, itemIds: Set<Long>): Long`
    - `suspend fun updateSupermarket(id: Long, name: String, itemIds: Set<Long>)`
    - `suspend fun deleteSupermarket(id: Long)`

#### `domain/repository/TransactionRunner.kt`

- **`TransactionRunner`** (interface) — Puerto: ejecuta varias llamadas como una sola transacción.
  - Operaciones:
    - `suspend fun <R> run(block: suspend () -> R): R`

### Lógica pura (`domain/item`, `domain/recipe`, `domain/reminder`)


#### `domain/item/SharedBoughtState.kt`

`withSharedBoughtState` y `boughtItemIds`.


#### `domain/recipe/MealPlanning.kt`

`mealPlanBetween`: expande repeticiones.


#### `domain/recipe/RecipeNutrition.kt`

`recipeNutrition` (suma los valores de los ingredientes) e `ingredientGrams` (peso de un ingrediente; unidades y paquetes, 100 g).

- **`IngredientNutrition`** (data class) — Lo que aporta un ingrediente: sus valores escalados a sus gramos.
  - Campos: `ingredient: RecipeIngredient`, `grams: Double`, `isEstimated: Boolean`, `facts: NutritionFacts`
- **`RecipeNutrition`** (data class) — Valores de la receta entera, lo que aporta cada ingrediente y cuántos cuentan, se estiman o no suman.
  - Campos: `total: NutritionFacts`, `byIngredient: List<IngredientNutrition>`, `withValues: Int`, `estimated: Int`, `withoutValues: Int`

#### `domain/recipe/RecipeNeeds.kt`

`ingredientStatus`, `referenceList`, `ingredientNeeds`.

- **`IngredientStatus`** (enum) — Estado de un ingrediente frente a la lista de referencia: falta / en lista / comprado.
- **`NeedSource`** (data class) — Receta de la dieta que necesita un ingrediente, con las fechas.
  - Campos: `recipeId: Long`, `recipeName: String`, `dates: List<LocalDate>`
- **`IngredientNeed`** (data class) — Elemento que necesitan las recetas planificadas, con cantidad total, estado y orígenes.
  - Campos: `itemId: Long`, `name: String`, `unit: ItemUnit`, `categoryId: Long?`, `quantity: Int`, `status: IngredientStatus`, `sources: List<NeedSource>`

#### `domain/recipe/Week.kt`

`startOfWeek`, `weekDays`, `endOfWeek`, `Clock.today`.


#### `domain/reminder/PurchaseReminders.kt`

`purchaseReminders`: calcula vencimientos. `notificationKey`, `intervalDays`, `reminderTime` y `REMINDER_HOUR`: clave de "ya notificado", intervalo en días y hora de aviso.


#### `domain/reminder/ReminderScheduler.kt`

- **`ReminderScheduler`** (interface) — Puerto: programa/cancela la comprobación periódica de recordatorios con el mecanismo de cada plataforma.

### Casos de uso (`domain/usecase/`)

Se invocan como función (`useCase(args)`). Los `Get…` devuelven `Flow`; los demás son `suspend`. Registrados con `factoryOf` en `UseCaseModule`.


**`usecase/backup/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `ExportDataUseCase` | `()` → `String` | Exporta todos los datos como texto JSON. |
| `ExportDatabaseUseCase` | `(fileName: String)` → `String` | Crea una copia SQLite temporal con ese nombre y devuelve su ruta. |
| `ImportDataUseCase` | `(content: String)` | Sustituye todos los datos por los de un JSON exportado. |
| `ImportDatabaseUseCase` | `(path: String)` | Sustituye los datos por los de un archivo SQLite (misma versión). |
| `LoadInitialDataUseCase` | `()` | Carga los datos de ejemplo una sola vez y solo si no hay datos. |

**`usecase/category/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `CreateCategoryUseCase` | `(name: String)` → `Long` | Crea categoría (nombre recortado). |
| `DeleteCategoryUseCase` | `(id: Long)` | Borra categoría; sus elementos quedan sin categoría. |
| `GetCategoriesUseCase` | `()` → `Flow<List<Category>>` | Categorías ordenadas por nombre. |
| `RenameCategoryUseCase` | `(id: Long, name: String)` | Renombra una categoría. |

**`usecase/item/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `AddItemsToListUseCase` | `(listId: Long, quantities: Map<Long, Int>)` | Añade varios elementos con cantidad; ignora cantidades ≤ 0. |
| `AddShoppingItemUseCase` | `(listId: Long, itemId: Long?, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?)` | Añade un elemento a una lista reutilizando uno existente si procede. |
| `CreateItemUseCase` | `(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)` | Crea un elemento en las listas/supermercados dados. |
| `DeleteItemUseCase` | `(id: Long)` | Borra el elemento de todas partes. |
| `DeletePurchaseUseCase` | `(id: Long)` | Borra un registro del historial. |
| `GetAllShoppingItemsUseCase` | `()` → `Flow<List<ShoppingItem>>` | Elementos de todas las listas (uno por pertenencia). |
| `GetItemPurchasesUseCase` | `(itemId: Long)` → `Flow<List<Purchase>>` | Historial de compras de un elemento. |
| `GetItemsUseCase` | `()` → `Flow<List<Item>>` | Catálogo de elementos. |
| `GetShoppingItemsUseCase` | `(listId: Long)` → `Flow<List<ShoppingItem>>` | Elementos de una lista. |
| `RemoveShoppingItemUseCase` | `(listId: Long, itemId: Long)` | Saca un elemento de una lista sin borrarlo. |
| `SetAllShoppingItemsCheckedUseCase` | `(listId: Long, isChecked: Boolean)` | Marca/desmarca toda la lista (compras solo de los no comprados). |
| `SetItemListsUseCase` | `(item: Item, listIds: Set<Long>)` | Deja el elemento en exactamente esas listas. |
| `ToggleShoppingItemCheckedUseCase` | `(listId: Long, itemId: Long, isChecked: Boolean)` | Marca/desmarca comprado (compartido entre listas; registra compra). |
| `UpdateItemUseCase` | `(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)` | Actualiza un elemento y sus listas/supermercados. |
| `UpdateShoppingItemUseCase` | `(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?)` | Actualiza nombre/unidad/categoría y cantidad en la lista. |

**`usecase/list/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `CreateShoppingListUseCase` | `(name: String)` → `Long` | Crea lista (nombre recortado). |
| `DeleteShoppingListUseCase` | `(id: Long)` | Borra una lista (los elementos se conservan). |
| `GetPinnedListIdUseCase` | `()` → `Flow<Long?>` | Id de la lista fijada. |
| `GetShoppingListsUseCase` | `()` → `Flow<List<ShoppingList>>` | Listas. |
| `RenameShoppingListUseCase` | `(id: Long, name: String)` | Renombra una lista. |
| `SetPinnedListIdUseCase` | `(id: Long?)` | Fija/desfija una lista. |

**`usecase/mealplan/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `AddToMealPlanUseCase` | `(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean = false)` | Planifica recetas en un día/comida, opcionalmente cada semana. |
| `GetMealPlanUseCase` | `(weekStart: LocalDate)` → `Flow<List<MealPlanEntry>>` | Entradas de la semana (repeticiones expandidas). |
| `GetUpcomingPlanUseCase` | `(recipeId: Long, from: LocalDate)` → `UpcomingPlan` | Cuánto está planificada una receta desde una fecha. |
| `RemoveFromMealPlanUseCase` | `(entry: MealPlanEntry)` | Quita una entrada de su día (una repetición se omite ese día). |
| `RemoveRecipeFromMealPlanUseCase` | `(recipeId: Long, from: LocalDate)` | Quita la receta de la dieta desde una fecha. |
| `StopRecurringMealUseCase` | `(recurringId: Long, from: LocalDate)` | Deja de repetir desde una fecha (o borra la repetición). |

**`usecase/recipe/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `CreateRecipeListUseCase` | `(recipeId: Long, name: String, quantities: Map<Long, Int>)` → `Long` | Crea la lista de la receta con sus ingredientes. |
| `DeleteRecipeUseCase` | `(id: Long)` | Borra la receta y la quita de la dieta. |
| `GetRecipesUseCase` | `()` → `Flow<List<Recipe>>` | Recetas con ingredientes. |
| `GetReferenceListIdUseCase` | `()` → `Flow<Long?>` | Id de la lista de referencia. |
| `SaveRecipeUseCase` | `(id: Long, name: String, instructions: String, prepMinutes: Int?, servings: Int, ingredients: List<RecipeIngredientInput>)` → `Long` | Crea/actualiza receta resolviendo sus ingredientes; la nueva crea su lista. |
| `SetReferenceListIdUseCase` | `(id: Long)` | Elige la lista de referencia. |

**`usecase/reminder/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `GetItemReminderUseCase` | `(itemId: Long)` → `Flow<PurchaseReminder?>` | Recordatorio calculado de un elemento (aunque estén desactivados). |
| `GetNotificationSettingsUseCase` | `()` → `Flow<NotificationSettings>` | Ajustes de recordatorios. |
| `SetNotificationPurchaseCountUseCase` | `(count: Int)` | Nº de compras a considerar. |
| `SetNotificationsEnabledUseCase` | `(enabled: Boolean)` | Activa/desactiva recordatorios. |
| `SyncReminderScheduleUseCase` | `()` | Alinea el planificador con el ajuste guardado. |
| `TakeDueRemindersUseCase` | `()` → `List<PurchaseReminder>` | Devuelve los recordatorios vencidos aún no notificados y los marca. |
| `ObserveUpcomingRemindersUseCase` | `()` → `Flow<List<PurchaseReminder>>` | Recordatorios actuales, el más próximo primero, al día con los datos. |
| `GetRestockItemsUseCase` | `(limit = RESTOCK_LIMIT)` → `Flow<List<RestockItem>>` | Los `limit` recordatorios más próximos (los comprados en alguna lista, detrás), con las listas donde cada uno sigue pendiente. |
| `ClaimRemindersToNotifyUseCase` | `(reminders, pendingKeys, limit)` → `List<PurchaseReminder>` | iOS: elige los que dejar programados y los marca como notificados. |
| `ReleasePendingRemindersUseCase` | `(pendingKeys)` | iOS: quita la marca a los programados que se retiraron sin mostrarse. |
| `ShareListUseCase` | `(listName, items)` → `String` | Enlace `listadelacompra://` de una lista (nombres de categoría, sin ids). |
| `ShareRecipeUseCase` | `(recipe)` → `String` | Enlace `listadelacompra://` de una receta. |
| `ReceiveSharedLinkUseCase` | `(link)` | Deja pendiente lo que trae un enlace abierto desde fuera, o lo marca ilegible. |
| `GetReceivedShareUseCase` | `()` → `Flow<ReceivedShare?>` | Lo recibido pendiente de añadir. |
| `DismissReceivedShareUseCase` | `()` | Olvida lo recibido. |
| `AddSharedListUseCase` | `(list, listId?)` → `Long` | Añade una lista recibida a una nueva o existente, uniendo por nombre. |
| `SaveSharedRecipeUseCase` | `(recipe)` → `Long` | Guarda una receta recibida como nueva, con su lista. |

**`usecase/settings/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `GetItemsViewModeUseCase` | `()` → `Flow<ViewMode>` | Vista de elementos. |
| `GetLanguageUseCase` | `()` → `StateFlow<AppLanguage>` | Idioma actual. |
| `GetThemeModeUseCase` | `()` → `Flow<ThemeMode>` | Modo de tema. |
| `GetThemePaletteUseCase` | `()` → `Flow<ThemePalette>` | Paleta. |
| `SetItemsViewModeUseCase` | `(viewMode: ViewMode)` | Guarda la vista. |
| `SetLanguageUseCase` | `(language: AppLanguage)` | Guarda el idioma. |
| `SetThemeModeUseCase` | `(themeMode: ThemeMode)` | Guarda el modo. |
| `SetThemePaletteUseCase` | `(palette: ThemePalette)` | Guarda la paleta. |

**`usecase/supermarket/`**

| Caso de uso | Parámetros → resultado | Qué hace |
|---|---|---|
| `CreateSupermarketUseCase` | `(name: String, itemIds: Set<Long>)` → `Long` | Crea supermercado con elementos. |
| `DeleteSupermarketUseCase` | `(id: Long)` | Borra supermercado. |
| `GetSupermarketsUseCase` | `()` → `Flow<List<Supermarket>>` | Supermercados con sus elementos. |
| `UpdateSupermarketUseCase` | `(id: Long, name: String, itemIds: Set<Long>)` | Renombra y fija sus elementos. |

**Fakes de test** (`commonTest/…/domain/usecase/fakes/`): ver [Tests](#tests).

---

## Datos

Implementa los puertos del dominio. Ver [modelo de datos](03-modelo-de-datos.md).

### Base de datos y ajustes (`data/local/`)


#### `data/local/AppDatabase.kt`

- **`AppDatabase`** (class) — Base de datos Room (v16, 13 entidades, esquema exportado). Expone los 7 DAOs. Nombre de archivo en `DATABASE_NAME`.
- **`AppDatabaseConstructor`** (object) — `expect object` que Room implementa por plataforma para construir `AppDatabase`.

#### `data/local/Converters.kt`

- **`Converters`** (class) — `TypeConverter`s de Room: `ItemUnit` y `MealType` ⇄ `String` (por `name`).

#### `data/local/Migrations.kt`

Objetos `Migration` (SQL a mano): `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`, `MIGRATION_6_7`, `MIGRATION_7_8`, `MIGRATION_8_9`, `MIGRATION_9_10`, `MIGRATION_10_11`, `MIGRATION_11_12`, `MIGRATION_12_13`, `MIGRATION_13_14`, `MIGRATION_14_15`.

#### `data/local/RoomTransactionRunner.kt`

- **`RoomTransactionRunner`** (class) — Implementa `TransactionRunner` con una transacción de escritura de Room; las llamadas a DAOs dentro comparten conexión.

#### `data/local/SettingsDataStore.kt`

- **`SettingsDataStore`** (class) — Envoltorio tipado sobre `DataStore<Preferences>`: una clave, un `Flow` y un setter por ajuste.
  - Además: `createSettingsDataStore(producePath)` construye el `DataStore<Preferences>`; constante `SETTINGS_DATASTORE_FILE`.

#### `data/local/AppLocaleStore.kt`

- **`AppLocaleStore`** (interface) — Puerto: lee/escribe el idioma de la app en el almacén propio de la plataforma (evita guardar una copia desfasada).

#### `data/local/TemporaryFiles.kt`

`expect fun temporaryFilePath(name)` y `expect fun deleteFile(path)`; `actual` en Android (`java.io.tmpdir`) e iOS (`NSTemporaryDirectory`).

### Entidades (`data/local/entity/`)


#### `data/local/entity/CategoryEntity.kt`

- **`CategoryEntity`** — tabla `categories`. Campos: `id: Long`, `name: String`

#### `data/local/entity/ItemEntity.kt`

- **`ItemEntity`** — tabla `products`. Campos: `id: Long`, `name: String`, `unit: ItemUnit`, `categoryId: Long?`, `createdAt: Long`

#### `data/local/entity/ListItemEntity.kt`

- **`ListItemEntity`** — tabla `list_items`. Campos: `listId: Long`, `itemId: Long`, `quantity: Int`, `isChecked: Boolean`

#### `data/local/entity/MealPlanEntryEntity.kt`

- **`MealPlanEntryEntity`** — tabla `meal_plan`. Campos: `id: Long`, `date: Long`, `meal: MealType`, `recipeId: Long`

#### `data/local/entity/PurchaseEntity.kt`

- **`PurchaseEntity`** — tabla `purchases`. Campos: `id: Long`, `itemId: Long`, `listId: Long?`, `purchasedAt: Long`

#### `data/local/entity/RecipeEntity.kt`

- **`RecipeEntity`** — tabla `recipes`. Campos: `id: Long`, `name: String`, `instructions: String`, `prepMinutes: Int?`, `servings: Int`, `createdAt: Long`

#### `data/local/entity/RecipeIngredientEntity.kt`

- **`RecipeIngredientEntity`** — tabla `recipe_ingredients`. Campos: `recipeId: Long`, `itemId: Long`, `quantity: Int`

#### `data/local/entity/RecipeIngredientRow.kt`

- **`RecipeIngredientRow`** — fila de consulta (no es tabla). Campos: `recipeId: Long`, `itemId: Long`, `name: String`, `quantity: Int`, `unit: ItemUnit`, `categoryId: Long?`

#### `data/local/entity/RecipeListEntity.kt`

- **`RecipeListEntity`** — tabla `recipe_lists`. Campos: `recipeId: Long`, `listId: Long`

#### `data/local/entity/RecurringMealEntity.kt`

- **`RecurringMealEntity`** — tabla `meal_plan_recurring`. Campos: `id: Long`, `dayOfWeek: Int`, `meal: MealType`, `recipeId: Long`, `startDate: Long`, `endDate: Long?`

#### `data/local/entity/RecurringMealSkipEntity.kt`

- **`RecurringMealSkipEntity`** — tabla `meal_plan_recurring_skips`. Campos: `recurringId: Long`, `date: Long`

#### `data/local/entity/ShoppingItemRow.kt`

- **`ShoppingItemRow`** — fila de consulta (no es tabla). Campos: `id: Long`, `listId: Long`, `name: String`, `quantity: Int`, `unit: ItemUnit`, `isChecked: Boolean`, `categoryId: Long?`, `createdAt: Long`

#### `data/local/entity/ShoppingListEntity.kt`

- **`ShoppingListEntity`** — tabla `shopping_lists`. Campos: `id: Long`, `name: String`, `createdAt: Long`

#### `data/local/entity/SupermarketEntity.kt`

- **`SupermarketEntity`** — tabla `supermarkets`. Campos: `id: Long`, `name: String`

#### `data/local/entity/SupermarketItemEntity.kt`

- **`SupermarketItemEntity`** — tabla `supermarket_items`. Campos: `supermarketId: Long`, `itemId: Long`

### DAOs (`data/local/dao/`)


#### `data/local/dao/BackupDao.kt`

- **`BackupTables`** (data class) — Contenedor con las filas de todas las tablas de usuario, usado para exportar/importar.
  - Campos: `lists: List<ShoppingListEntity>`, `categories: List<CategoryEntity>`, `items: List<ItemEntity>`, `listItems: List<ListItemEntity>`, `supermarkets: List<SupermarketEntity>`, `supermarketItems: List<SupermarketItemEntity>`, `purchases: List<PurchaseEntity>`, `recipes: List<RecipeEntity>`, `recipeIngredients: List<RecipeIngredientEntity>`, `recipeLists: List<RecipeListEntity>`, `mealPlan: List<MealPlanEntryEntity>`, `recurringMeals: List<RecurringMealEntity>`, `recurringMealSkips: List<RecurringMealSkipEntity>`
- **`BackupDao`** (class) — DAO de copias de seguridad: lee todo en una transacción, borra en orden hijos→padres e inserta padres→hijos (`replaceAll`, `insertAllIfEmpty`).
  - Funciones: `getLists`, `getCategories`, `getItems`, `getListItems`, `getSupermarkets`, `getSupermarketItems`, `getPurchases`, `getRecipes`, `getRecipeIngredients`, `getRecipeLists`, `getMealPlan`, `getRecurringMeals`, `getRecurringMealSkips`, `getAll`, `insertLists`, `insertCategories`, `insertItems`, `insertListItems`, `insertSupermarkets`, `insertSupermarketItems`, `insertPurchases`, `insertRecipes`, `insertRecipeIngredients`, `insertRecipeLists`, `insertMealPlan`, `insertRecurringMeals`, `insertRecurringMealSkips`, `isEmpty`, `deleteRecurringMealSkips`, `deleteRecurringMeals`, `deleteMealPlan`, `deleteRecipeLists`, `deleteRecipeIngredients`, `deleteRecipes`, `deletePurchases`, `deleteSupermarketItems`, `deleteListItems`, `deleteSupermarkets`, `deleteItems`, `deleteCategories`, `deleteLists`, `replaceAll`, `insertAllIfEmpty`

#### `data/local/dao/CategoryDao.kt`

- **`CategoryDao`** (interface) — Consultas de la tabla `categories` (alta, renombrado, borrado, listado por nombre).
  - Funciones: `getAll`, `findIdByName`, `rename`, `deleteById`, `insert`

#### `data/local/dao/MealPlanDao.kt`

- **`MealPlanDao`** (class) — Dieta: `meal_plan` (días puntuales), `meal_plan_recurring` (repeticiones semanales) y `meal_plan_recurring_skips` (omisiones).
  - Funciones: `getEntries`, `insertEntries`, `deleteEntry`, `countEntriesFrom`, `deleteEntriesFrom`, `getRecurringIdsFrom`, `getRecurring`, `getSkips`, `getRecurringById`, `hasOpenRecurring`, `insertRecurring`, `setRecurringEnd`, `deleteRecurring`, `insertSkip`, `insertRecurringMeals`

#### `data/local/dao/RecipeDao.kt`

- **`RecipeDao`** (class) — Recetas, sus ingredientes (`recipe_ingredients`) y la lista asociada (`recipe_lists`); `saveRecipe` es transaccional.
  - Funciones: `getRecipes`, `getIngredients`, `getRecipeLists`, `insertRecipeList`, `insertRecipe`, `updateRecipe`, `deleteRecipe`, `deleteIngredients`, `insertIngredient`, `saveRecipe`

#### `data/local/dao/ShoppingItemDao.kt`

- **`ShoppingItemDao`** (class) — El DAO más grande: elementos (`items`), pertenencia a listas (`list_items`), supermercados de cada elemento y compras (`purchases`). Contiene las operaciones compuestas `createItem`, `updateItemAndLists`, `addItemsToList`, `updateInList`.
  - Funciones: `getForList`, `getAllInLists`, `getItems`, `getListItems`, `getSupermarketItems`, `insertItem`, `insertListItem`, `insertSupermarketItem`, `updateItem`, `setQuantity`, `updateChecked`, `updateAllChecked`, `uncheckInAllLists`, `getListItemsOf`, `updateItemUnit`, `findIdsByName`, `getPurchases`, `getAllPurchases`, `insertPurchase`, `deletePurchase`, `removeFromList`, `deleteItem`, `getListIds`, `removeFromSupermarket`, `getSupermarketIds`, `addItemsToList`, `updateInList`, `createItem`, `updateItemAndLists`

#### `data/local/dao/ShoppingListDao.kt`

- **`ShoppingListDao`** (interface) — Consultas de `shopping_lists`.
  - Funciones: `getAll`, `insert`, `rename`, `deleteById`

#### `data/local/dao/SupermarketDao.kt`

- **`SupermarketDao`** (class) — Supermercados (`supermarkets`) y los elementos de cada uno (`supermarket_items`).
  - Funciones: `getAll`, `getSupermarketItems`, `insert`, `insertSupermarketItem`, `rename`, `deleteById`, `deleteSupermarketItem`, `getItemIds`, `create`, `update`

### Mappers (`data/mapper/`)


#### `data/mapper/BackupMapper.kt`

Funciones de extensión: `ShoppingListEntity.toBackup(…)`, `BackupList.toEntity(…)`, `CategoryEntity.toBackup(…)`, `BackupCategory.toEntity(…)`, `ItemEntity.toBackup(…)`, `BackupItem.toEntity(…)`, `ListItemEntity.toBackup(…)`, `BackupListItem.toEntity(…)`, `SupermarketEntity.toBackup(…)`, `BackupSupermarket.toEntity(…)`, `SupermarketItemEntity.toBackup(…)`, `BackupSupermarketItem.toEntity(…)`, `PurchaseEntity.toBackup(…)`, `BackupPurchase.toEntity(…)`, `RecipeEntity.toBackup(…)`, `BackupRecipe.toEntity(…)`, `RecipeIngredientEntity.toBackup(…)`, `BackupRecipeIngredient.toEntity(…)`, `RecipeListEntity.toBackup(…)`, `BackupRecipeList.toEntity(…)`, `MealPlanEntryEntity.toBackup(…)`, `BackupMealPlanEntry.toEntity(…)`, `RecurringMealEntity.toBackup(…)`, `BackupRecurringMeal.toEntity(…)`, `RecurringMealSkipEntity.toBackup(…)`, `BackupRecurringMealSkip.toEntity(…)`.

#### `data/mapper/CategoryMapper.kt`

Funciones de extensión: `CategoryEntity.toDomain(…)`, `Category.toEntity(…)`.

#### `data/mapper/PurchaseMapper.kt`

Funciones de extensión: `PurchaseEntity.toDomain(…)`.

#### `data/mapper/RecipeMapper.kt`

Funciones de extensión: `RecipeEntity.toDomain(…)`, `RecipeIngredientRow.toDomain(…)`, `MealPlanEntryEntity.toDomain(…)`, `MealPlanEntry.toEntity(…)`, `RecurringMealEntity.toDomain(…)`.

#### `data/mapper/ShoppingItemMapper.kt`

Funciones de extensión: `ShoppingItemRow.toDomain(…)`, `ItemEntity.toDomain(…)`.

#### `data/mapper/ShoppingListMapper.kt`

Funciones de extensión: `ShoppingListEntity.toDomain(…)`, `ShoppingList.toEntity(…)`.

#### `data/mapper/SupermarketMapper.kt`

Funciones de extensión: `SupermarketEntity.toDomain(…)`.

### Copia de seguridad JSON (`data/backup/`)


#### `data/backup/BackupData.kt`

DTOs `@Serializable` del archivo de exportación; independientes de las entidades Room. `BackupData.CURRENT_VERSION = 1`.

- **`BackupData`** — `version: Int`, `exportedAt: Long`, `lists: List<BackupList>`, `categories: List<BackupCategory>`, `items: List<BackupItem>`, `listItems: List<BackupListItem>`, `supermarkets: List<BackupSupermarket>`, `supermarketItems: List<BackupSupermarketItem>`, `purchases: List<BackupPurchase>`, `recipes: List<BackupRecipe>`, `recipeIngredients: List<BackupRecipeIngredient>`, `recipeLists: List<BackupRecipeList>`, `mealPlan: List<BackupMealPlanEntry>`, `recurringMeals: List<BackupRecurringMeal>`, `recurringMealSkips: List<BackupRecurringMealSkip>`
- **`BackupList`** — `id: Long`, `name: String`, `createdAt: Long`
- **`BackupCategory`** — `id: Long`, `name: String`
- **`BackupItem`** — `id: Long`, `name: String`, `unit: String`, `categoryId: Long?`, `createdAt: Long?`
- **`BackupListItem`** — `listId: Long`, `itemId: Long`, `quantity: Int`, `isChecked: Boolean`
- **`BackupSupermarket`** — `id: Long`, `name: String`
- **`BackupSupermarketItem`** — `supermarketId: Long`, `itemId: Long`
- **`BackupPurchase`** — `id: Long`, `itemId: Long`, `listId: Long?`, `purchasedAt: Long`
- **`BackupRecipe`** — `id: Long`, `name: String`, `instructions: String`, `prepMinutes: Int?`, `servings: Int`, `createdAt: Long`
- **`BackupRecipeIngredient`** — `recipeId: Long`, `itemId: Long`, `quantity: Int`
- **`BackupRecipeList`** — `recipeId: Long`, `listId: Long`
- **`BackupMealPlanEntry`** — `id: Long`, `date: Long`, `meal: String`, `recipeId: Long`
- **`BackupRecurringMeal`** — `id: Long`, `dayOfWeek: Int`, `meal: String`, `recipeId: Long`, `startDate: Long`, `endDate: Long?`
- **`BackupRecurringMealSkip`** — `recurringId: Long`, `date: Long`

### Repositorios — implementaciones (`data/repository/`)


#### `data/repository/BackupRepositoryImpl.kt`

- **`BackupRepositoryImpl`** (class) — Exporta a/importa desde JSON (`BackupData`) usando `BackupDao`; valida la versión del formato.
  - Depende de: `BackupDao`, `Clock`. Implementa: `BackupRepository`

#### `data/repository/CategoryRepositoryImpl.kt`

- **`CategoryRepositoryImpl`** (class) — Delegación en `CategoryDao` con mapeo a `Category`.
  - Depende de: `CategoryDao`. Implementa: `CategoryRepository`

#### `data/repository/DatabaseFileRepositoryImpl.kt`

- **`DatabaseFileRepositoryImpl`** (class) — Copia de la BD como archivo SQLite (`VACUUM INTO`) e importación por `ATTACH` con comprobación de versión. Contiene la lista `TABLES`.
  - Depende de: `AppDatabase`. Implementa: `DatabaseFileRepository`

#### `data/repository/ItemRepositoryImpl.kt`

- **`ItemRepositoryImpl`** (class) — Elementos y compras sobre `ShoppingItemDao`; inyecta `Clock` para `createdAt`.
  - Depende de: `ShoppingItemDao`, `Clock`. Implementa: `ItemRepository`

#### `data/repository/MealPlanRepositoryImpl.kt`

- **`MealPlanRepositoryImpl`** (class) — Combina entradas, repeticiones y omisiones y las expande con `mealPlanBetween`; gestiona altas, omisiones y fin de repeticiones.
  - Depende de: `MealPlanDao`. Implementa: `MealPlanRepository`

#### `data/repository/RecipeRepositoryImpl.kt`

- **`RecipeRepositoryImpl`** (class) — Recetas con sus ingredientes y lista asociada sobre `RecipeDao`; inyecta `Clock`.
  - Depende de: `RecipeDao`, `Clock`. Implementa: `RecipeRepository`

#### `data/repository/SettingsRepositoryImpl.kt`

- **`SettingsRepositoryImpl`** (class) — Implementa a la vez 5 interfaces de ajustes sobre `SettingsDataStore` y `AppLocaleStore`; mantiene el idioma en un `StateFlow`.
  - Depende de: `SettingsDataStore`, `AppLocaleStore`. Implementa: `AppearanceSettingsRepository`, `ReminderSettingsRepository`, `RecipeSettingsRepository`, `ListSettingsRepository`, `InitialDataRepository`

#### `data/repository/ShoppingItemRepositoryImpl.kt`

- **`ShoppingItemRepositoryImpl`** (class) — Elementos como miembros de listas sobre `ShoppingItemDao`.
  - Depende de: `ShoppingItemDao`. Implementa: `ShoppingItemRepository`

#### `data/repository/ShoppingListRepositoryImpl.kt`

- **`ShoppingListRepositoryImpl`** (class) — Listas sobre `ShoppingListDao`; inyecta `Clock`.
  - Depende de: `ShoppingListDao`, `Clock`. Implementa: `ShoppingListRepository`

#### `data/repository/SupermarketRepositoryImpl.kt`

- **`SupermarketRepositoryImpl`** (class) — Supermercados y sus elementos sobre `SupermarketDao`.
  - Depende de: `SupermarketDao`. Implementa: `SupermarketRepository`

---

## DI (inyección de dependencias)


#### `di/AppModule.kt`

Declara: `platformModule`, `clockModule`, `appModules`, `initKoin`.

#### `di/DatabaseModule.kt`

Declara: `databaseModule`.

#### `di/RepositoryModule.kt`

Declara: `repositoryModule`.

#### `di/UseCaseModule.kt`

Declara: `useCaseModule`.

#### `di/ViewModelModule.kt`

Declara: `viewModelModule`.

Ver [arquitectura › Inyección de dependencias](02-arquitectura.md#inyección-de-dependencias-koin).

---

## Presentación

Ver [presentación](05-presentacion.md). Por carpeta de pantalla; los *composables* se listan por nombre.


### `presentation/catalog/`


#### `presentation/catalog/CatalogScreen.kt`

Pantalla principal: Scaffold + drawer + dock, y una pestaña por `CatalogTab`.

- **`CatalogTab`** (enum) — Pestañas de la pantalla principal (LISTS, MEAL_PLAN, RECIPES, ITEMS y las secciones CATEGORIES, SUPERMARKETS).
  - Valores: `LISTS`, `MEAL_PLAN`, `RECIPES`, `ITEMS`, `CATEGORIES`, `SUPERMARKETS`
  - Composables: `CatalogScreen`

#### `presentation/catalog/components/AppDrawerContent.kt`

Contenido del menú lateral (acceso a "Por reponer", a los registros de compra y a ajustes).

  - Composables: `AppDrawerContent`

#### `presentation/catalog/components/FloatingDock.kt`

Barra inferior flotante con pestañas y botón central de crear.

  - Composables: `FloatingDock`
  - (+1 composables privados de apoyo)

#### `presentation/catalog/components/ItemSectionTabs.kt`

Pestañas Elementos | Categorías | Supermercados bajo el título.

  - Composables: `ItemSectionTabs`

### `presentation/categories/`


#### `presentation/categories/CategoriesScreen.kt`

`CategoriesTab`: lista de categorías con crear/renombrar/borrar.

  - Composables: `CategoriesTab`
  - (+1 composables privados de apoyo)

#### `presentation/categories/CategoriesViewModel.kt`

- **`CategoryEntry`** (data class) — Categoría con los elementos que la usan.
  - Campos: `category: Category`, `itemCount: Int`, `itemNames: List<String>`
- **`CategoryUsageFilter`** (enum) — Filtro de categorías según si están en uso.
  - Valores: `ALL`, `WITH_ITEMS`, `EMPTY`
  - Métodos públicos: `onSearchQueryChange`, `toggleSortOrder`, `onUsageFilterChange`, `toggleFiltersVisible`, `clearFilters`, `create`, `rename`, `delete`
- **`CategoriesUiState`** (data class) — Estado de la pantalla de categorías.
  - Campos: `entries: List<CategoryEntry>`, `searchQuery: String`, `sortOrder: SortOrder`, `usageFilter: CategoryUsageFilter`, `filtersVisible: Boolean`, `totalCount: Int`, `withItemsCount: Int`, `maxItemCount: Int`
- **`CategoriesViewModel`** (class) — CRUD de categorías con filtro de uso y búsqueda.
  - Métodos públicos: `onSearchQueryChange`, `toggleSortOrder`, `onUsageFilterChange`, `toggleFiltersVisible`, `clearFilters`, `create`, `rename`, `delete`

#### `presentation/categories/components/CategoryCard.kt`

Tarjeta de categoría con sus elementos.

  - Composables: `CategoryCard`
  - (+1 composables privados de apoyo)

### `presentation/common/`


#### `presentation/common/AppSheet.kt`

Hoja inferior base (`AppSheet`) y fila de botones (`SheetButtons`).

  - Composables: `AppSheet`, `SheetButtons`

#### `presentation/common/CategoryFilter.kt`

- **`CategoryFilter`** (sealed interface) — Opción del filtro por categoría (`Of(id)` o `Uncategorized`).

#### `presentation/common/Chips.kt`

`Tag`, `FilterOptionChip`, `FilterChipRow`.

  - Composables: `Tag`, `FilterOptionChip`, `FilterChipRow`

#### `presentation/common/Charts.kt`

Gráficas dibujadas a mano (sin librería): barras horizontales y tarta en anillo con leyenda.

- **`ChartEntry`** (data class) — Un valor de una gráfica: etiqueta, valor, texto y color.
  - Campos: `label: String`, `value: Double?`, `valueText: String`, `color: Color`, `isPart: Boolean`
  - Composables: `BarChart`, `PieChart`

#### `presentation/common/ConfirmSheet.kt`

Hoja de confirmación.

  - Composables: `ConfirmSheet`

#### `presentation/common/FilePickers.kt`

`expect` de guardar/abrir JSON y SQLite.


#### `presentation/common/ItemFilterOptions.kt`

- **`ItemFilterOptions`** (class) — Lógica pura de los filtros por categoría/supermercado compartida por detalle de lista y pantalla de elementos.
  - Métodos públicos: `validCategoryId`, `availableCategories`, `availableSupermarkets`, `matches`

#### `presentation/common/ListRow.kt`

Fila genérica, icono, menú de opciones y cabecera de grupo.

  - Composables: `ListRow`, `RowIcon`, `RowOptionsMenu`, `GroupHeader`

#### `presentation/common/NotificationPermission.kt`

`expect` del permiso de notificaciones y de `areRemindersSupported`.


#### `presentation/common/ProgressRing.kt`

Anillo de progreso con segmentos.

- **`RingSegment`** (data class) — Tramo de color de un `ProgressRing`.
  - Campos: `fraction: Float`, `color: Color`
  - Composables: `ProgressRing`, `ProgressRing`

#### `presentation/common/RecipeUi.kt`

Utilidades de UI de recetas/dieta: nombres de días, rango de semana, iconos, chips de estado, selector de lista, interruptor de repetición.

  - Composables: `dayShortName`, `dayLongName`, `everyDayName`, `weekRangeText`, `plannedDaysText`, `recipeMeta`, `RecipeIcon`, `MissingTag`, `StatusChip`, `ListSelector`, `SectionHeader`, `RepeatWeeklySwitch`, `RecipeArt`

#### `presentation/common/ScreenComponents.kt`

Botones de cabecera, título, buscador, estados vacíos, botón de filtros.

  - Composables: `SectionLabel`, `headerButtonColors`, `BackButton`, `MenuButton`, `SortToggleButton`, `ScreenTitle`, `SearchField`, `NoSearchResults`, `NoFilteredResults`, `FiltersButton`

#### `presentation/common/SegmentedTabs.kt`

Pestañas segmentadas.

  - Composables: `SegmentedTabs`

#### `presentation/common/SortOrder.kt`

- **`SortOrder`** (enum) — Orden ascendente/descendente.
  - Valores: `ASCENDING`, `DESCENDING`

#### `presentation/common/SupermarketFilter.kt`

- **`SupermarketFilter`** (sealed interface) — Opción del filtro por supermercado (`Of(id)` o `NoSupermarket`).

#### `presentation/common/TextFieldSheet.kt`

Hoja con un campo de texto.

  - Composables: `TextFieldSheet`

#### `presentation/common/TextReader.kt`

Interfaz `TextReader` y `expect rememberTextReader`.

- **`TextReader`** (interface) — Puerto de lectura en voz alta (`speak`, `stop`, `isSpeaking`).
  - Métodos públicos: `speak`, `stop`

### `presentation/detail/`


#### `presentation/detail/CheckedFilter.kt`

- **`CheckedFilter`** (enum) — Filtro comprado/pendiente (ALL, PENDING, CHECKED).
  - Valores: `ALL`, `PENDING`, `CHECKED`

#### `presentation/detail/ShoppingListDetailScreen.kt`

Pantalla de detalle de lista.

  - Composables: `ShoppingListDetailScreen`
  - (+10 composables privados de apoyo)

#### `presentation/detail/ShoppingListDetailUiState.kt`

- **`CategoryGroup`** (data class) — Grupo de elementos de una categoría en la vista agrupada.
  - Campos: `category: Category?`, `items: List<ShoppingItem>`, `checkedCount: Int`, `totalCount: Int`
- **`ShoppingListDetailUiState`** (data class) — Estado del detalle de lista: elementos visibles, grupos, filtros, sugerencias, contadores.
  - Campos: `items: List<ShoppingItem>`, `groups: List<CategoryGroup>`, `categories: List<Category>`, `searchQuery: String`, `sortOrder: SortOrder`, `checkedFilter: CheckedFilter`, `categoryFilter: Set<CategoryFilter>`, `filterCategories: List<Category>`, `hasUncategorized: Boolean`, `supermarketFilter: Set<SupermarketFilter>`, `filterSupermarkets: List<Supermarket>`, `hasWithoutSupermarket: Boolean`, `supermarketNames: Map<Long, List<String>>`, `filtersVisible: Boolean`, `viewMode: ViewMode`, `expandedCategoryIds: Set<Long?>`, `totalCount: Int`, `checkedCount: Int`, `suggestions: List<Item>`, `catalogItems: List<Item>`

#### `presentation/detail/ShoppingListDetailViewModel.kt`

- **`ShoppingListDetailViewModel`** (class) — Lógica del detalle de lista: búsqueda, orden, filtros, vista agrupada plegable, alta/edición/marcado de elementos.
  - Métodos públicos: `toggleFiltersVisible`, `toggleCategoryExpanded`, `toggleAllCategoriesExpanded`, `onSearchQueryChange`, `toggleSortOrder`, `onCheckedFilterChange`, `toggleCategoryFilter`, `clearCategoryFilter`, `toggleSupermarketFilter`, `clearSupermarketFilter`, `clearFilters`, `toggleViewMode`, `addItem`, `updateItem`, `toggleChecked`, `toggleAllChecked`, `addCategory`, `addSupermarket`, `removeItem`

#### `presentation/detail/components/ItemSheet.kt`

Hoja para crear/editar un elemento de la lista (con sugerencias).

- **`ItemInput`** (data class) — Datos introducidos en la hoja de elemento.
  - Campos: `name: String`, `quantity: Int`, `unit: ItemUnit`, `categoryId: Long?`, `listIds: Set<Long>`, `supermarketIds: Set<Long>`, `existingItemId: Long?`
  - Composables: `ItemSheet`
  - (+3 composables privados de apoyo)

#### `presentation/detail/components/ItemUnitDisplay.kt`

Textos de unidad y plurales de cantidad.


#### `presentation/detail/components/ShoppingItemRow.kt`

Fila de elemento con check redondo.

  - Composables: `ShoppingItemRow`, `RoundCheck`

### `presentation/itemdetail/`


#### `presentation/itemdetail/ItemDetailScreen.kt`

Pantalla de detalle de elemento.

  - Composables: `ItemDetailScreen`
  - (+5 composables privados de apoyo)

#### `presentation/itemdetail/ItemDetailUiState.kt`

- **`PurchaseRecord`** (data class) — Compra mostrada en el detalle de un elemento.
  - Campos: `id: Long`, `purchasedAt: Long`, `listName: String?`
- **`ListMembership`** (data class) — Lista y si el elemento está en ella.
  - Campos: `listId: Long`, `name: String`, `inList: Boolean`, `isCurrent: Boolean`
- **`ItemDetailUiState`** (data class) — Estado del detalle de elemento.
  - Campos: `isLoaded: Boolean`, `item: ShoppingItem?`, `listName: String`, `categoryName: String?`, `supermarketNames: List<String>`, `purchases: List<PurchaseRecord>`, `forecast: ItemForecast?`, `weeklyPurchases: List<Int>`, `lists: List<ListMembership>`, `categories: List<Category>`

#### `presentation/itemdetail/ItemDetailViewModel.kt`

- **`ItemDetailViewModel`** (class) — Detalle de un elemento en una lista: previsión de próxima compra, historial y pertenencia a listas.
  - Métodos públicos: `onDeletePurchase`, `onListToggle`, `onEdit`, `onRemoveFromList`

#### `presentation/itemdetail/ItemForecast.kt`

`itemForecast` y `weeklyPurchaseCounts` (tira de 8 semanas).

- **`ItemForecast`** (data class) — Previsión: días restantes, intervalo en días y fracción transcurrida.
  - Campos: `daysLeft: Int`, `intervalDays: Int`, `elapsed: Float`

#### `presentation/itemdetail/PurchaseDateFormat.kt`

`formatPurchaseDate`: fecha de compra legible.


#### `presentation/itemdetail/components/PurchasesSheet.kt`

Hoja con el historial de compras.

  - Composables: `PurchasesSheet`
  - (+1 composables privados de apoyo)

### `presentation/items/`


#### `presentation/items/AllItemsScreen.kt`

`AllItemsTab`: catálogo de elementos.

  - Composables: `AllItemsTab`
  - (+5 composables privados de apoyo)

#### `presentation/items/AllItemsViewModel.kt`

- **`ItemEntry`** (data class) — Elemento con los nombres de sus listas, categoría y supermercados.
  - Campos: `item: Item`, `listNames: List<String>`, `categoryName: String?`, `supermarketNames: List<String>`
- **`ListFilter`** (sealed interface) — Filtro de la pantalla de elementos por listas.
  - Métodos públicos: `toggleFiltersVisible`, `onSearchQueryChange`, `onListFilterChange`, `toggleCategoryFilter`, `clearCategoryFilter`, `toggleSupermarketFilter`, `clearSupermarketFilter`, `clearFilters`, `onSortChange`, `create`, `update`, `addToList`, `delete`
- **`AllItemsUiState`** (data class) — Estado del catálogo de elementos.
  - Campos: `entries: List<ItemEntry>`, `categories: List<Category>`, `allLists: List<ShoppingList>`, `supermarkets: List<Supermarket>`, `lists: List<ShoppingList>`, `hasItemsWithoutList: Boolean`, `listFilter: ListFilter`, `categoryFilter: Set<CategoryFilter>`, `filterCategories: List<Category>`, `hasUncategorized: Boolean`, `categoryCounts: Map<Long?, Int>`, `supermarketFilter: Set<SupermarketFilter>`, `filterSupermarkets: List<Supermarket>`, `hasWithoutSupermarket: Boolean`, `filtersVisible: Boolean`, `searchQuery: String`, `sort: NameDateSort`, `totalCount: Int`, `listCount: Int`
- **`AllItemsViewModel`** (class) — Catálogo de todos los elementos con búsqueda, filtros y orden.
  - Métodos públicos: `toggleFiltersVisible`, `onSearchQueryChange`, `onListFilterChange`, `toggleCategoryFilter`, `clearCategoryFilter`, `toggleSupermarketFilter`, `clearSupermarketFilter`, `clearFilters`, `onSortChange`, `create`, `update`, `addToList`, `delete`

#### `presentation/common/NameDateSort.kt`

- **`NameDateSort`** (enum) — Orden por nombre o por fecha de creación (elementos y listas). `comparator(...)` lo convierte en un `Comparator`; `SortMenuButton` es el selector, con una sobrecarga genérica (`options`, `label`, `shortLabel`) para otros órdenes como `PurchaseRecordsSort`.
  - Valores: `NAME_ASCENDING`, `NAME_DESCENDING`, `NEWEST_FIRST`, `OLDEST_FIRST`

#### `presentation/items/components/ItemTile.kt`

Tarjeta de elemento del catálogo.

  - Composables: `ItemTile`
  - (+2 composables privados de apoyo)

### `presentation/lists/`


#### `presentation/lists/ShoppingListsScreen.kt`

`ShoppingListsTab`: listas.

  - Composables: `ShoppingListsTab`
  - (+2 composables privados de apoyo)

#### `presentation/lists/ShoppingListsUiState.kt`

Incluye `shoppingListEntries(lists, items, pinnedId)`.

- **`ShoppingListEntry`** (data class) — Lista con su progreso y pendientes.
  - Campos: `shoppingList: ShoppingList`, `itemCount: Int`, `checkedCount: Int`, `pendingItems: List<ShoppingItem>`, `isPinned: Boolean`
- **`ShoppingListsUiState`** (data class) — Estado de la pantalla de listas (lista destacada y resto).
  - Campos: `shoppingLists: List<ShoppingListEntry>`

#### `presentation/lists/ShoppingListsViewModel.kt`

- **`ShoppingListsViewModel`** (class) — Listas con progreso, fijar, crear, renombrar y borrar.
  - Métodos públicos: `createList`, `togglePinned`, `renameList`, `deleteList`

#### `presentation/lists/components/ShoppingListTiles.kt`

Tarjeta destacada, tarjeta normal, fila de completadas, línea de pendiente.

- **`ListActions`** (class) — Acciones del menú ⋮ de cada lista.
  - Composables: `FeaturedListTile`, `ListTile`, `CompletedListRow`, `PendingItemLine`
  - (+2 composables privados de apoyo)

### `presentation/mealplan/`


#### `presentation/mealplan/MealPlanScreen.kt`

`MealPlanTab`: agenda semanal.

  - Composables: `MealPlanTab`
  - (+7 composables privados de apoyo)

#### `presentation/mealplan/MealPlanViewModel.kt`

- **`DaySummary`** (data class) — Día de la tira semanal con su nº de recetas.
  - Campos: `date: LocalDate`, `recipeCount: Int`, `isToday: Boolean`
- **`PlannedRecipe`** (data class) — Receta planificada con su entrada de dieta y nº de ingredientes sin comprar.
  - Campos: `entry: MealPlanEntry`, `recipe: Recipe`, `notBoughtCount: Int?`
- **`MealSection`** (data class) — Recetas de una comida de un día.
  - Campos: `meal: MealType`, `recipes: List<PlannedRecipe>`
- **`DayPlan`** (data class) — Día de la agenda con sus comidas.
  - Campos: `date: LocalDate`, `isToday: Boolean`, `isPast: Boolean`, `sections: List<MealSection>`
- **`MealPlanUiState`** (data class) — Estado de la dieta semanal.
  - Campos: `weekStart: LocalDate`, `selectedDate: LocalDate`, `days: List<DaySummary>`, `sections: List<MealSection>`, `agenda: List<DayPlan>`, `plannedCount: Int`, `isCurrentWeek: Boolean`, `referenceList: ShoppingList?`, `missingCount: Int`, `recipes: List<Recipe>`, `plannedDates: Map<Long, List<LocalDate>>`
- **`MealPlanViewModel`** (class) — Dieta: navegación por semanas, añadir/quitar recetas, repeticiones.
  - Métodos públicos: `selectDate`, `previousWeek`, `nextWeek`, `currentWeek`, `addRecipes`, `removeEntry`, `stopRepeating`

#### `presentation/mealplan/components/AddRecipesSheet.kt`

Hoja para elegir recetas a planificar.

  - Composables: `AddRecipesSheet`

### `presentation/missing/`


#### `presentation/missing/MissingIngredientsScreen.kt`

Pantalla "qué falta" de una semana.

  - Composables: `MissingIngredientsScreen`
  - (+6 composables privados de apoyo)

#### `presentation/missing/MissingIngredientsViewModel.kt`

- **`NeedGroup`** (data class) — Necesidades agrupadas por categoría.
  - Campos: `categoryName: String?`, `needs: List<IngredientNeed>`
- **`MissingView`** (enum) — Vista de lo que falta: por receta o por ingrediente.
  - Valores: `BY_RECIPE`, `BY_INGREDIENT`
  - Métodos públicos: `onViewChange`, `onStatusChange`, `toggleChecked`, `selectReferenceList`, `addCheckedToList`
- **`MissingIngredientsUiState`** (data class) — Estado de la pantalla "qué falta".
  - Campos: `weekStart: LocalDate`, `isLoaded: Boolean`, `lists: List<ShoppingList>`, `referenceList: ShoppingList?`, `hasPlannedRecipes: Boolean`, `status: IngredientStatus`, `groups: List<NeedGroup>`, `counts: Map<IngredientStatus, Int>`, `unchecked: Set<Long>`, `view: MissingView`, `byRecipe: List<RecipeNeedGroup>`, `missingNeeds: List<IngredientNeed>`
- **`MissingIngredientsViewModel`** (class) — Compara la dieta de una semana con la lista de referencia y añade los faltantes.
  - Métodos públicos: `onViewChange`, `onStatusChange`, `toggleChecked`, `selectReferenceList`, `addCheckedToList`

#### `presentation/missing/RecipeNeeds.kt`

`needsByRecipe`: agrupa necesidades por receta.

- **`RecipeNeedGroup`** (data class) — Receta de la semana con sus días y lo que necesita.
  - Campos: `recipeId: Long`, `recipeName: String`, `dates: List<LocalDate>`, `needs: List<IngredientNeed>`

### `presentation/navigation/`


#### `presentation/navigation/AppNavHost.kt`

`NavHost` con todas las rutas.

  - Composables: `AppNavHost`

#### `presentation/navigation/Screen.kt`

- **`Screen`** (sealed interface) — Rutas de navegación type-safe (`@Serializable`).

### `presentation/recipedetail/`


#### `presentation/recipedetail/CookingSteps.kt`

`cookingSteps` (parte el texto en pasos) y `stepIngredients` (ingredientes citados en un paso).


#### `presentation/recipedetail/NutrientBreakdown.kt`

`nutrientBars` (lo que aporta cada ingrediente, de mayor a menor) y `nutrientSlices` (porciones de la tarta, con «Otros» si no caben).

- **`Nutrient`** (enum) — Valor nutricional por el que se desglosa: energía, grasas, saturadas, hidratos, azúcares, proteínas, fibra, sal.
- **`BreakdownSlice`** (data class) — Una porción: un ingrediente o varios juntos como «Otros» (`colorSlot` null).
  - Campos: `ingredients: List<IngredientNutrition>`, `value: Double`, `colorSlot: Int?`

#### `presentation/recipedetail/RecipeDetailScreen.kt`

Detalle de receta.

  - Composables: `RecipeDetailScreen`
  - (+5 composables privados de apoyo)

#### `presentation/recipedetail/RecipeDetailViewModel.kt`

- **`PlanSlot`** (data class) — Comida de un día donde se puede planificar la receta.
  - Campos: `date: LocalDate`, `meal: MealType`
- **`PlanRemoval`** (data class) — Entrada de dieta a quitar (y si se deja de repetir).
  - Campos: `entry: MealPlanEntry`, `stopRepeating: Boolean`
- **`PlanWeek`** (data class) — Días de una semana en que la receta está planificada.
  - Campos: `weekStart: LocalDate`, `entries: List<MealPlanEntry>`
- **`IngredientLine`** (data class) — Ingrediente con su estado frente a la lista y su `quantity: Double` para las personas elegidas (`toBuy`: redondeada hacia arriba).
  - Campos: `ingredient: RecipeIngredient`, `status: IngredientStatus`
- **`RecipeDetailUiState`** (data class) — Estado del detalle de receta.
  - Campos: `isLoaded: Boolean`, `recipe: Recipe?`, `lines: List<IngredientLine>`, `lists: List<ShoppingList>`, `referenceList: ShoppingList?`, `listItems: Map<Long, List<ShoppingItem>>`, `plannedEntries: List<MealPlanEntry>`, `servings: Int`, `nutrition: RecipeNutrition?`; `toBuy` (ingredientes con la cantidad a añadir a una lista)
- **`RecipeDetailViewModel`** (class) — Detalle de receta: ingredientes vs. lista, añadir faltantes, crear lista, planificar, borrar, valor nutricional.
  - Métodos públicos: `missingIn`, `selectReferenceList`, `addToList`, `createList`, `setBought`, `showPlanWeek`, `updatePlan`, `delete`

#### `presentation/recipedetail/components/AddToListSheet.kt`

Hoja para añadir ingredientes a una lista.

  - Composables: `AddToListSheet`

#### `presentation/recipedetail/components/IngredientSheet.kt`

Hoja de ingrediente.

  - Composables: `IngredientSheet`

#### `presentation/recipedetail/components/PlanRecipeSheet.kt`

Hoja para planificar la receta.

  - Composables: `PlanRecipeSheet`

#### `presentation/recipedetail/components/RecipeNutritionCard.kt`

Valor nutricional de la receta entera, alternando barras y tarta, con botón para desglosarlo por ingrediente y avisos de estimados y sin datos.

  - Composables: `RecipeNutritionCard`

### `presentation/restock/`
#### `presentation/restock/RestockScreen.kt`

"Por reponer" (desde el menú lateral): los elementos que antes toca volver a comprar, los vencidos marcados y las listas donde ya están pendientes.

  - Composables: `RestockScreen`

#### `presentation/restock/RestockViewModel.kt`

- **`RestockRow`** (data class) — Fila: elemento, previsión y nombres de las listas donde está pendiente.
  - Campos: `itemId: Long`, `name: String`, `forecast: ItemForecast`, `pendingListNames: List<String>`, `isBought: Boolean`; `isOverdue` (vencido y no comprado)
- **`RestockSort`** (enum) — Orden de "Por reponer": `SOONEST_FIRST`, `NAME_ASCENDING`, `NAME_DESCENDING`; `sorted(rows)` reordena los mismos elementos con los comprados al final.
- **`RestockUiState`** (data class) — Estado de "Por reponer".
  - Campos: `isLoaded: Boolean`, `items: List<RestockRow>`, `sort: RestockSort`
- **`RestockViewModel`** (class) — Combina `GetRestockItemsUseCase` con los nombres de las listas, calcula la previsión con el `Clock` y aplica el orden elegido.
  - Métodos públicos: `onSortChange`

### `presentation/recipeeditor/`


#### `presentation/recipeeditor/RecipeEditorScreen.kt`

Editor de receta.

  - Composables: `RecipeEditorScreen`
  - (+3 composables privados de apoyo)

#### `presentation/recipeeditor/RecipeEditorViewModel.kt`

- **`IngredientDraft`** (data class) — Ingrediente en edición.
  - Campos: `key: Long`, `itemId: Long?`, `name: String`, `quantity: Int`, `unit: ItemUnit`, `categoryId: Long?`, `supermarketIds: Set<Long>`
- **`RecipeEditorUiState`** (data class) — Estado del editor de recetas.
  - Campos: `isNew: Boolean`, `isLoaded: Boolean`, `name: String`, `prepMinutes: String`, `servings: Int`, `instructions: String`, `ingredients: List<IngredientDraft>`, `items: List<Item>`, `categories: List<Category>`, `supermarkets: List<Supermarket>`, `planQuestion: UpcomingPlan?`, `isSaved: Boolean`
- **`RecipeEditorViewModel`** (class) — Crear/editar receta; avisa de lo planificado al guardar.
  - Métodos públicos: `onNameChange`, `onPrepMinutesChange`, `onInstructionsChange`, `saveIngredient`, `acceptSuggestion`, `rejectSuggestion`, `removeIngredient`, `save`, `answerPlanQuestion`, `dismissPlanQuestion`

### `presentation/recipes/`


#### `presentation/recipes/RecipesScreen.kt`

`RecipesTab`: recetas.

  - Composables: `RecipesTab`
  - (+3 composables privados de apoyo)

#### `presentation/recipes/RecipesViewModel.kt`

Incluye `upcomingMeal(hour)` y `featuredMeal(planned, hour)`.

- **`RecipeFilter`** (enum) — Filtro de recetas.
  - Valores: `ALL`, `IN_MEAL_PLAN`, `HAVE_EVERYTHING`, `QUICK`
  - Métodos públicos: `onSearchQueryChange`, `onFilterChange`, `clearFilters`
- **`RecipeEntry`** (data class) — Receta con ingredientes sin comprar.
  - Campos: `recipe: Recipe`, `missingCount: Int?`, `plannedDates: List<LocalDate>`
- **`TodayRecipe`** (data class) — Receta de hoy que toca a continuación.
  - Campos: `entry: RecipeEntry`, `meal: MealType`
- **`RecipesUiState`** (data class) — Estado del listado de recetas.
  - Campos: `entries: List<RecipeEntry>`, `totalCount: Int`, `plannedCount: Int`, `filter: RecipeFilter`, `searchQuery: String`, `today: TodayRecipe?`
- **`RecipesViewModel`** (class) — Listado de recetas con filtro, búsqueda y receta de hoy destacada.
  - Métodos públicos: `onSearchQueryChange`, `onFilterChange`, `clearFilters`

### `presentation/settings/`


#### `presentation/settings/BackupUiState.kt`

- **`BackupMessage`** (enum) — Mensaje tras exportar/importar.
  - Valores: `EXPORTED`, `EXPORT_FAILED`, `IMPORTED`, `IMPORT_FAILED`, `DATABASE_EXPORTED`, `DATABASE_EXPORT_FAILED`, `DATABASE_IMPORTED`, `DATABASE_IMPORT_FAILED`
- **`PendingExport`** (data class) — Exportación JSON lista para guardar.
  - Campos: `fileName: String`, `content: String`
- **`PendingDatabaseExport`** (data class) — Copia SQLite lista para guardar.
  - Campos: `fileName: String`, `path: String`
- **`BackupUiState`** (data class) — Estado de copias de seguridad en ajustes.
  - Campos: `isWorking: Boolean`, `pendingExport: PendingExport?`, `pendingDatabaseExport: PendingDatabaseExport?`, `message: BackupMessage?`

#### `presentation/settings/SettingsScreen.kt`

Pantalla de ajustes.

  - Composables: `SettingsScreen`
  - (+6 composables privados de apoyo)

#### `presentation/settings/SettingsViewModel.kt`

- **`SettingsViewModel`** (class) — Ajustes: tema, paleta, idioma, recordatorios, exportar/importar JSON y SQLite.
  - Métodos públicos: `currentLanguage`, `onThemeModeSelected`, `onThemePaletteSelected`, `onLanguageSelected`, `onNotificationsEnabledChange`, `onNotificationPurchaseCountChange`, `onExportClick`, `onExportLaunched`, `onExportResult`, `onImportFileRead`, `onExportDatabaseClick`, `onDatabaseExportLaunched`, `onDatabaseExportResult`, `onImportDatabaseFilePicked`, `onBackupMessageShown`

### `presentation/supermarkets/`


#### `presentation/supermarkets/SupermarketsScreen.kt`

`SupermarketsTab`.

  - Composables: `SupermarketsTab`
  - (+3 composables privados de apoyo)

#### `presentation/supermarkets/SupermarketsViewModel.kt`

- **`StoreItem`** (data class) — Elemento visto desde un supermercado.
  - Campos: `item: Item`, `categoryName: String?`
- **`SupermarketsUiState`** (data class) — Estado de supermercados.
  - Campos: `supermarkets: List<Supermarket>`, `items: List<Item>`, `categories: List<Category>`, `selected: Supermarket?`, `showingAdded: Boolean`, `searchQuery: String`, `storeItems: List<StoreItem>`, `addedCount: Int`, `notAddedCount: Int`
- **`SupermarketsViewModel`** (class) — CRUD de supermercados y asignación de elementos.
  - Métodos públicos: `select`, `showAdded`, `onSearchQueryChange`, `toggleItem`, `create`, `update`, `delete`

#### `presentation/supermarkets/components/SupermarketEditor.kt`

Editor de supermercado y sus elementos.

  - Composables: `SupermarketEditor`
  - (+3 composables privados de apoyo)

---

## Tema


#### `ui/theme/Color.kt`

Seis paletas × claro/oscuro como `PaletteColors`.

- **`PaletteColors`** (class) — Los colores de una paleta en un modo; se convierten a `ColorScheme`.

#### `ui/theme/Theme.kt`

`ListaDelaCompraTheme`, `colorSchemeFor`, formas.


#### `ui/theme/Type.kt`

`appTypography()` con Manrope.


---

## Específico de plataforma

Ver [plataformas](06-plataformas.md).


### `androidMain`

#### `androidMain/data/local/AndroidAppLocaleStore.kt`

- **`AndroidAppLocaleStore`** (class) — Implementación Android con `AppCompatDelegate.setApplicationLocales`; persiste y recrea la actividad.
#### `androidMain/data/local/TemporaryFiles.android.kt`

  - `actual`: `temporaryFilePath`, `deleteFile`
#### `androidMain/data/reminder/ReminderWorker.kt`

- **`ReminderWorker`** (class) — `CoroutineWorker` que toma los recordatorios vencidos y los notifica. **No renombrar.**
#### `androidMain/data/reminder/WorkManagerReminderScheduler.kt`

- **`WorkManagerReminderScheduler`** (class) — Trabajo periódico diario a las ~10:00 con WorkManager.
#### `androidMain/di/PlatformModule.android.kt`

  - `actual`: `platformModule`
#### `androidMain/presentation/common/FilePickers.android.kt`

  - `actual`: `rememberJsonFileSaver`, `rememberJsonFileOpener`, `rememberDatabaseFileSaver`, `rememberDatabaseFileOpener`
#### `androidMain/presentation/common/NotificationPermission.android.kt`

  - `actual`: `areRemindersSupported`, `rememberNotificationPermissionRequester`
#### `androidMain/presentation/common/TextReader.android.kt`

  - `actual`: `rememberTextReader`
#### `androidMain/presentation/notification/ReminderNotifier.kt`

- **`ReminderNotifier`** (class) — Canal y notificaciones de recordatorio (una por elemento, agrupadas).

### `iosMain`

#### `iosMain/data/local/IosAppLocaleStore.kt`

- **`IosAppLocaleStore`** (class) — Implementación iOS sobre la clave `AppleLanguages` de `NSUserDefaults`.
#### `iosMain/data/local/TemporaryFiles.ios.kt`

  - `actual`: `temporaryFilePath`, `deleteFile`
#### `iosMain/data/reminder/LocalNotificationReminderScheduler.kt`

- **`LocalNotificationReminderScheduler`** (class) — Planificador de iOS: programa notificaciones locales de antemano y las mantiene al día con los datos.
#### `iosMain/di/PlatformModule.ios.kt`

  - `actual`: `platformModule`
#### `iosMain/presentation/common/FilePickers.ios.kt`

  - `actual`: `rememberJsonFileSaver`, `rememberJsonFileOpener`, `rememberDatabaseFileSaver`, `rememberDatabaseFileOpener`
#### `iosMain/presentation/common/NotificationPermission.ios.kt`

  - `actual`: `areRemindersSupported`, `rememberNotificationPermissionRequester`
#### `iosMain/presentation/common/TextReader.ios.kt`

  - `actual`: `rememberTextReader`

- `androidMain/res/drawable/ic_notification_reminder.xml` — icono de la notificación.

---

## Tests

Los nombres de test están en inglés (son frases en backticks que describen la regla). Estilo: `kotlin.test`; fakes en memoria que re-emiten tras cada cambio como Room. Ver [guía](08-guia-de-contribucion.md#tests).


#### `commonTest/AppViewModelTest.kt`

3 tests: `launching loads the starter data and schedules the reminders once`; `the theme follows the saved setting`; `the colors follow the saved palette`

#### `commonTest/data/mapper/BackupMapperTest.kt`

8 tests: `entities survive a round trip through the backup`; `recipes and the diet survive a round trip through the backup`; `recurring meals survive a round trip through the backup`; `an invalid day of the week is rejected`; `an unknown meal is rejected`; `an unknown unit is rejected`; `an item without creation date gets the fallback one`; `missing tables are read as empty`

#### `commonTest/data/mapper/PurchaseMapperTest.kt`

1 tests: `toDomain keeps every field, including a deleted list`

#### `commonTest/data/mapper/ShoppingItemMapperTest.kt`

2 tests: `row toDomain maps all fields`; `item entity toDomain maps all fields and its lists`

#### `commonTest/data/mapper/ShoppingListMapperTest.kt`

2 tests: `entity toDomain maps all fields`; `domain toEntity maps all fields`

#### `commonTest/data/mapper/SupermarketMapperTest.kt`

2 tests: `supermarket entity toDomain maps all fields and its items`; `item entity toDomain keeps its supermarkets`

#### `commonTest/domain/recipe/MealPlanningTest.kt`

5 tests: `a recurring meal shows on its day of the week`; `it repeats every week in a longer range`; `it doesn't show before it starts, after it ends or on skipped days`; `a day entry for the same meal and recipe isn't repeated`; `day entries and recurring meals are merged by date`

#### `commonTest/domain/recipe/RecipeNeedsTest.kt`

5 tests: `status depends on whether the item is in the list and bought`; `quantities add up across recipes and repeated days`; `needs are compared with the list items`; `entries of unknown recipes are ignored`; `reference list is the saved one, else the first, else none`

#### `commonTest/domain/recipe/RecipeNutritionTest.kt`

5 tests: `grams and kilograms scale the values per 100 g`; `each ingredient with values tells what it adds, in the recipe's order`; `units and packs count as 100 g whatever their quantity`; `a supermarket product is used when there is no general one`; `ingredients without values add nothing and are counted apart`

#### `commonTest/domain/recipe/WeekTest.kt`

2 tests: `weeks start on Monday`; `a week has seven days and may span two months`

#### `commonTest/domain/reminder/PurchaseRemindersTest.kt`

10 tests: `item bought every two weeks is due two weeks after its last purchase`; `only the latest purchases are used`; `interval is the average between the purchases used`; `purchases are used whatever their order`; `items with fewer than two purchases get no reminder`; `purchases all at the same moment give no reminder`; `a count below two still uses two purchases`; `a reminder is shown at the reminder hour of its due day`; `a reminder due after the reminder hour waits for the next day`; `a reminder already due is shown at the next reminder hour from now`

#### `commonTest/domain/usecase/ClaimRemindersToNotifyUseCaseTest.kt`

6 tests: `new reminders are claimed and marked as notified`; `a reminder already shown is not claimed again`; `a pending reminder is claimed again`; `buying again replaces the reminder`; `reminders over the limit wait and pending ones left out lose their mark`; `released reminders are notified later`

#### `commonTest/domain/usecase/CreateShoppingListUseCaseTest.kt`

1 tests: `invoke trims the name before creating the list`

#### `commonTest/domain/usecase/CreateSupermarketUseCaseTest.kt`

1 tests: `invoke trims the name and keeps the chosen items`

#### `commonTest/domain/usecase/LoadInitialDataUseCaseTest.kt`

3 tests: `invoke imports the bundled data once on a fresh install`; `invoke keeps existing data and doesn't try again`; `invoke retries on the next launch if the file can't be read`

#### `commonTest/domain/usecase/RemoveRecipeFromMealPlanUseCaseTest.kt`

4 tests: `the upcoming plan counts the days from today on and whether it repeats`; `a recipe planned only in the past has no upcoming plan`; `removing it deletes its days from today on and keeps the past and other recipes`; `removing it stops its recurring meals, deleting those that hadn't started`

#### `commonTest/domain/usecase/SaveRecipeUseCaseTest.kt`

8 tests: `invoke trims the texts and drops empty ingredients`; `a zero preparation time is saved as unknown`; `an ingredient named like an existing item reuses it and only changes its unit`; `a new ingredient creates its item with its category and supermarkets`; `two ingredients of the same item keep the last quantity`; `a new recipe gets a shopping list named after it with its ingredients`; `editing a recipe doesn't create another list`; `an ingredient bought in another list comes bought in the recipe list`

#### `commonTest/domain/usecase/ShoppingItemUseCasesTest.kt`

15 tests: `typing the name of an item not in the list reuses it`; `an item with that name already in the list is not reused, a new one is created`; `the picked item is used even if another one has the typed name`; `without a matching item a new one is created`; `marking an item as bought records a purchase`; `marking an already bought item again records nothing`; `unmarking keeps the purchases`; `an item not in the list records nothing`; `an item bought in another list records nothing when marked here`; `unmarking an item unmarks it in every list`; `marking all records a purchase only of the items not bought yet`; `unmarking all records nothing`; `marking all records nothing for the items bought in another list`; `unmarking all unmarks those items in every list`; `an item bought in another list comes bought`

#### `commonTest/domain/usecase/StopRecurringMealUseCaseTest.kt`

3 tests: `stopping it after it started keeps it until the day before`; `stopping it from its first day on deletes it`; `stopping one that doesn't exist does nothing`

#### `commonTest/domain/usecase/TakeDueRemindersUseCaseTest.kt`

5 tests: `nothing is due before the expected purchase date`; `a due item is notified once`; `an item bought before its date is not notified`; `buying again after a reminder starts a new one`; `nothing is notified while reminders are off`

#### `commonTest/domain/usecase/fakes/InMemoryCatalog.kt`

- **`InMemoryShoppingLists`** (class)
- **`InMemoryCategories`** (class)
- **`InMemorySupermarkets`** (class)
- **`InMemoryAppearance`** (class)

#### `commonTest/domain/usecase/fakes/InMemoryItems.kt`

- **`DirectTransactionRunner`** (object)
- **`FakeClock`** (class)
- **`ListEntry`** (data class)
- **`InMemoryItems`** (class)

#### `commonTest/presentation/categories/CategoriesViewModelTest.kt`

1 tests: `each category lists its items by name and the fullest one sets the scale`

#### `commonTest/presentation/common/ItemFilterOptionsTest.kt`

7 tests: `only the categories and supermarkets with items are offered, in the given order`; `a deleted category or supermarket counts as none`; `selected options without items are dropped`; `nothing selected lets every item pass`; `an item passes if its category is one of the selected`; `an item in several supermarkets passes if any of them is selected`; `category and supermarket selections must both match`

#### `commonTest/presentation/detail/ShoppingListDetailViewModelTest.kt`

4 tests: `the search also matches the category name`; `items not in the list are offered as suggestions`; `toggling all marks every item bought, then every item pending`; `searching opens the groups with results and clearing it closes them again`

#### `commonTest/presentation/itemdetail/ItemForecastTest.kt`

4 tests: `days left round up until the item is due`; `it is due today on the day and overdue afterwards`; `the elapsed part of the interval stays between 0 and 1`; `purchases are counted by week, oldest week first, ignoring older ones`

#### `commonTest/presentation/itemdetail/PurchaseDateFormatTest.kt`

2 tests: `formats day, month, year and time with zero padding`; `uses the given time zone`

#### `commonTest/presentation/items/AllItemsViewModelTest.kt`

6 tests: `category and supermarket filters narrow the items`; `each category counts its items, whatever the filters`; `an item can be added to a list without leaving its other lists`; `a selected category left without items is forgotten, not just hidden`; `the list filter falls back to every item when its list is left empty`; `items can be sorted by name or by when they were created`

#### `commonTest/presentation/lists/ShoppingListEntryTest.kt`

3 tests: `pending sheet opens with more pending items than the preview maximum`; `pending sheet does not open when the summary already shows every pending item`; `preview keeps only the first pending items`

#### `commonTest/presentation/lists/ShoppingListsUiStateTest.kt`

6 tests: `the first list with something to buy is featured and the rest follow in order`; `nothing is featured when every list is bought or empty`; `pending items are added up across lists`; `an item bought in one list counts as bought in every list it is in`; `the pinned list is featured even with nothing to buy`; `only the pinned list is marked as pinned`

#### `commonTest/presentation/missing/RecipeNeedsTest.kt`

1 tests: `needs are grouped by recipe in the order of the week, an item under every recipe that needs it`

#### `commonTest/presentation/recipedetail/NutrientBreakdownTest.kt`

4 tests: `bars go biggest first and leave out what adds nothing`; `with few ingredients each keeps its place in the recipe as color`; `with many ingredients the smallest are folded into others`; `nothing is folded when few of many ingredients add the nutrient`

#### `commonTest/presentation/recipedetail/CookingStepsTest.kt`

4 tests: `each line is a step, without its number or bullet`; `steps numbered on a single line are split by their numbers`; `text without numbers is a single step`; `a step mentions an ingredient by name or by its first word, ignoring accents and plurals`

#### `commonTest/presentation/recipes/FeaturedMealTest.kt`

3 tests: `the next planned meal from the upcoming one is featured`; `once every planned meal is past the last one stays featured`; `nothing is featured on a day without recipes`

#### `commonTest/presentation/supermarkets/SupermarketsViewModelTest.kt`

2 tests: `the first supermarket is shown until another one is picked`; `toggling an item adds it to the selected supermarket or takes it out`

#### `androidHostTest/di/KoinGraphTest.kt`

1 tests: `every definition finds what it needs`

---

## Cómo regenerar este inventario

Este documento no se genera en el build: mantenlo a mano al añadir, renombrar o borrar clases, siguiendo el mismo formato (descripción, campos, métodos públicos). Para ver qué clases existen realmente: `git ls-files "*.kt"`.
