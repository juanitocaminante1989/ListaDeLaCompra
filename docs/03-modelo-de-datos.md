# 3. Modelo de datos

Base de datos: **Room multiplataforma** sobre SQLite embebido (`BundledSQLiteDriver`, misma versión
de SQLite en Android e iOS). Archivo `lista_de_la_compra.db`. **Versión actual: 15**.

- Android: `context.getDatabasePath("lista_de_la_compra.db")`.
- iOS: carpeta `Documents/`.
- Consultas en `Dispatchers.IO` (`setQueryCoroutineContext`).
- Los esquemas de cada versión se exportan a `shared/schemas/…AppDatabase/N.json`
  (`exportSchema = true`) y **se commitean**: Room los usa para validar migraciones.

## Idea central: elemento ≠ elemento-en-una-lista

Un **elemento** (`Item`: "Leche") existe una sola vez en el catálogo y puede estar en **varias
listas**. Lo específico de cada lista (cantidad y si está comprado) vive en la tabla de unión
`list_items`. Por eso hay dos modelos de dominio:

| Modelo         | Representa | Campos propios |
|----------------|------------|----------------|
| `Item`         | El elemento en el catálogo | `name`, `unit`, `categoryId`, `createdAt`, `listIds`, `supermarketIds` |
| `ShoppingItem` | El elemento **tal y como aparece en una lista** | Lo de `Item` + `listId`, `quantity`, `isChecked`. Su `id` es el id del `Item`. |

## Diagrama de relaciones

```
shopping_lists ──< list_items >── products >── categories
      │  ▲                          │ ▲
      │  │                          │ └──< supermarket_items >── supermarkets
      │  │                          │
      │  │                          ├──< purchases >── shopping_lists (SET NULL)
      │  │                          │
      │  └── recipe_lists ──┐       └──< recipe_ingredients >── recipes
      │                     └────────────────────────────────────┤
      └──────────────────────────────────────────────────────────┤
                                                      meal_plan >┤
                                           meal_plan_recurring >─┘
                                      meal_plan_recurring_skips >── meal_plan_recurring
```

## Tablas

`PK` clave primaria. Entre paréntesis, el comportamiento `ON DELETE` de cada clave foránea.
Todas las fechas/instantes son **epoch millis** salvo `date` (ver nota).

| Tabla | Columnas | Claves foráneas | Notas |
|-------|----------|-----------------|-------|
| `shopping_lists` | `id` PK auto, `name`, `createdAt` | — | |
| `categories` | `id` PK auto, `name` | — | `name` **único** (índice). |
| `products` | `id` PK auto, `name`, `unit`, `categoryId?`, `createdAt`, `offCode?`, `offName?`, `offBrand?`, `energyKcal?`, `fat?`, `saturatedFat?`, `carbohydrates?`, `sugars?`, `fiber?`, `proteins?`, `salt?` | `categoryId → categories` (SET NULL) | `unit` guardado como texto (`UNITS/GRAMS/KILOGRAMS/PACKS`). Las columnas `off*` y de nutrientes son el producto **general** de Open Food Facts enlazado (`@Embedded NutritionColumns`): valores **por 100 g/ml** (kcal y gramos); todas nulas = sin enlazar (desde la v12). |
| `list_items` | `listId`, `itemId`, `quantity`, `isChecked` — PK (`listId`,`itemId`) | `listId → shopping_lists` (CASCADE), `itemId → products` (CASCADE) | La pertenencia de un elemento a una lista. |
| `supermarkets` | `id` PK auto, `name` | — | |
| `supermarket_items` | `supermarketId`, `itemId` — PK compuesta; columnas Open Food Facts como en `products` | ambas CASCADE | Dónde se puede comprar cada elemento, y su producto de Open Food Facts **en ese supermercado** (desde la v13). Desde la v15, también su precio allí (`@Embedded PriceColumns`, todas nulables): `price` en euros, `priceGrams?` (tamaño en g o ml; nulo = por unidad) y `priceDate` (días desde 1970-01-01). Quitar el elemento del supermercado borra ese producto y ese precio. Desde la v16, el producto de EasyCompra al que está enlazado allí (`@Embedded StoreLinkColumns`, nulables: `storeChain`, `storeProductId`, `storeProductName`) y si el precio y el producto vienen de él (`priceFromStore`, `nutritionFromStore`, `INTEGER NOT NULL DEFAULT 0`); solo esos se refrescan solos. Las inserciones son `IGNORE`, así que editar no los pierde. |
| `purchases` | `id` PK auto, `itemId`, `listId?`, `purchasedAt` | `itemId → products` (CASCADE), `listId → shopping_lists` (**SET NULL**) | Cada vez que un elemento pasó de "no comprado" a "comprado". Se **conserva** al desmarcar. Base de los recordatorios. |
| `recipes` | `id` PK auto, `name`, `instructions`, `prepMinutes?`, `servings` (por defecto 2), `createdAt` | — | `instructions` es texto libre (ver `cookingSteps`). `servings`: para cuántas personas son las cantidades de sus ingredientes (desde la v14; las recetas anteriores quedan en 2). |
| `recipe_ingredients` | `recipeId`, `itemId`, `quantity` — PK compuesta | ambas CASCADE | La cantidad va en la unidad del `Item`. |
| `recipe_lists` | `recipeId` PK, `listId` | `recipeId → recipes` (CASCADE), `listId → shopping_lists` (CASCADE) | **A lo sumo una** lista "de la receta". |
| `meal_plan` | `id` PK auto, `date`, `meal`, `recipeId` | `recipeId → recipes` (CASCADE) | Plan para **un día concreto**. Índice único (`date`,`meal`,`recipeId`). `date` = días desde 1970-01-01. `meal` = texto del enum `MealType`. |
| `meal_plan_recurring` | `id` PK auto, `dayOfWeek` (1=lun…7=dom), `meal`, `recipeId`, `startDate`, `endDate?` | `recipeId → recipes` (CASCADE) | Receta que **se repite cada semana**. `endDate` nulo = sin fin. |
| `meal_plan_recurring_skips` | `recurringId`, `date` — PK compuesta | `recurringId → meal_plan_recurring` (CASCADE) | Días concretos en los que una repetición se omite sin pararla. |

> **Cuidado con los dos formatos de fecha**: los instantes (`createdAt`, `purchasedAt`) son epoch
> **millis**; las fechas de calendario (`meal_plan.date`, `startDate`, `endDate`, `skips.date`) son
> días desde 1970-01-01 (`LocalDate.toEpochDays()`).

### Consecuencias de las claves foráneas (lo que ocurre al borrar)

| Borro… | Efecto |
|--------|--------|
| una **lista** | Se borran sus `list_items` y su vínculo `recipe_lists`. Los elementos **se conservan**. Sus `purchases` quedan con `listId = NULL`. |
| un **elemento** | Se borra de todas las listas, supermercados, recetas (`recipe_ingredients`) y su historial de compras. |
| una **categoría** | Sus elementos pasan a "sin categoría" (`categoryId = NULL`). |
| un **supermercado** | Se borran sus vínculos; los elementos se conservan. |
| una **receta** | Se borran ingredientes, vínculo con su lista, entradas de dieta y repeticiones (con sus omisiones). Los elementos y **la lista de la receta se conservan**. |

## Sobre la dieta semanal (planes puntuales vs. repetidos)

Hay dos tablas porque son dos conceptos:

- `meal_plan`: "el martes 21 comida: lentejas" (una fila por día).
- `meal_plan_recurring` (+ `skips`): "todos los martes comida: lentejas, desde el 21".

`MealPlanRepositoryImpl.getEntries(from, to)` combina tres `Flow` (entradas, repeticiones, omisiones)
y la función pura `mealPlanBetween` (`domain/recipe/MealPlanning.kt`) **expande** las repeticiones a
entradas por día. Una repetición no duplica lo que ya hay planificado ese día para la misma
receta y comida. Las entradas expandidas llevan `recurringId` y `id = 0`.

Quitar una aparición de una repetición = insertar una fila en `skips`. Detener una repetición =
poner `endDate` (o borrarla si aún no había empezado). Ver [reglas](04-dominio-y-reglas.md#dieta-semanal).

## Entidades, DAOs y mappers

| Archivo | Rol |
|---------|-----|
| `data/local/entity/*Entity.kt` | Una clase por tabla. Mantén los KDoc: describen el comportamiento de borrado. |
| `data/local/dao/*Dao.kt` | `ShoppingListDao`, `ShoppingItemDao` (items, list_items, supermercado-items, purchases), `CategoryDao`, `SupermarketDao`, `RecipeDao`, `MealPlanDao`, `BackupDao`. |
| `data/local/Converters.kt` | `ItemUnit` y `MealType` ⇄ `String` (por `name`). **Renombrar un valor de enum rompe los datos guardados.** |
| `data/mapper/*Mapper.kt` | Entidad ⇄ dominio (`toDomain()`, `toEntity()`) y entidad ⇄ DTO de backup (`toBackup()`). |

Los DAOs usan `@Transaction` en operaciones compuestas (p. ej. `createItem`, `updateItemAndLists`,
`insertRecurringMeals`, `BackupDao.replaceAll`).

## Migraciones

Definidas en `data/local/Migrations.kt` (objetos `Migration`, SQL a mano con `connection.execSQL`) y
registradas en `di/DatabaseModule.kt`. **No hay `fallbackToDestructiveMigration`**: una migración
mal hecha o ausente hace que la app falle al abrir la BD (preferible a perder datos en silencio).

| De → A | Cambio |
|--------|--------|
| 1→2 | `unit` en los elementos (por defecto `UNITS`). |
| 2→3 | Tabla `categories` y `categoryId` (se reconstruye `shopping_items`). |
| 3→4 | **Elementos independientes de listas**: `shopping_items` se divide en `items` + `list_items`. Los ids se conservan. |
| 4→5 | Supermercados y `supermarket_items`. |
| 5→6 | Tabla `purchases` (historial). |
| 6→7 | `items.createdAt` (los existentes reciben la hora de migración). |
| 7→8 | Recetas, ingredientes y `meal_plan`. |
| 8→9 | Repeticiones semanales y omisiones. |
| 9→10 | `recipe_lists` (lista de la compra de cada receta). |
| 10→11 | La tabla `items` pasa a llamarse `products` (se recrea su índice `categoryId`). Los ids se conservan. |
| 11→12 | Columnas de Open Food Facts en `products` (producto general), nulables. |
| 12→13 | Las mismas columnas en `supermarket_items` (producto en cada supermercado). |
| 13→14 | `recipes.servings` (por defecto 2). |
| 14→15 | `price`, `priceGrams` y `priceDate` en `supermarket_items` (precio en cada supermercado), nulables. |
| 15→16 | `storeChain`, `storeProductId`, `storeProductName` (nulables) y `priceFromStore`, `nutritionFromStore` (`NOT NULL DEFAULT 0`) en `supermarket_items`: enlace a EasyCompra. |

Cómo añadir una: ver [guía de contribución](08-guia-de-contribucion.md#cambiar-el-esquema-de-la-base-de-datos).

## Dos formatos de copia de seguridad

No confundir (detalle en [datos y ajustes](07-datos-y-ajustes.md#copias-de-seguridad)):

1. **JSON** (`BackupData`): formato propio, desacoplado del esquema Room, con campo `version`
   (actual: 1). Sirve para mover datos entre dispositivos.
2. **Archivo SQLite**: copia literal de la BD (`VACUUM INTO`), para abrirla en un workbench SQLite y
   volver a importarla. Exige **la misma versión de esquema**.

## Datos que NO están en Room

Los **ajustes** viven en un `DataStore<Preferences>` (`settings.preferences_pb`), no en la BD y no
entran en las copias de seguridad. Claves: `is_dark_theme` (def. `true`), `theme_palette`,
`items_view_mode`, `initial_data_loaded`, `notifications_enabled`, `notification_purchase_count`
(def. 5), `notified_reminders`, `muted_reminder_items`, `reference_list_id`, `meal_plan_view`, `pinned_list_id`. El **idioma** lo guarda la
propia plataforma. Ver [datos y ajustes](07-datos-y-ajustes.md#ajustes).
