---
name: elementos
description: Trabajo con los elementos/productos de la app - el catálogo de la pestaña Elementos, el detalle de un elemento, su pertenencia a listas (ShoppingItem), el estado comprado compartido entre listas, el historial de compras (purchases), la previsión de próxima compra (las pantallas Registros de compra y Por reponer tienen su skill `registros-y-reposicion`). Úsala al crear, cambiar, depurar o testear cualquier cosa de elementos o compras.
---

# Elementos

Idea central: **elemento ≠ elemento-en-una-lista**.

| Modelo | Qué es |
|--------|--------|
| `Item` | El producto del catálogo, una sola vez: `name`, `unit` (`ItemUnit`: `UNITS/GRAMS/KILOGRAMS/PACKS`), `categoryId?`, `createdAt`, `listIds`, `supermarketIds`, `nutrition?` (producto general de Open Food Facts) `supermarketNutrition` (producto en cada uno de sus supermercados, por id) y `supermarketPrices` (`ItemPrice` en cada uno, por id). |
| `ShoppingItem` | Ese elemento dentro de **una** lista: lo de `Item` + `listId`, `quantity` (entero), `isChecked`. Su `id` es el del `Item`. Tabla `list_items`. |
| `Purchase` | Cada vez que el elemento pasó de no comprado a comprado (`itemId`, `listId?`, `purchasedAt` epoch millis). |

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Qué | Fichero |
|-----|---------|
| Modelos | `S/domain/model/Item.kt`, `ShoppingItem.kt`, `ItemUnit.kt`, `Purchase.kt` |
| Repositorios | `S/domain/repository/ItemRepository.kt` (catálogo + compras), `ShoppingItemRepository.kt` (pertenencia a listas) → `S/data/repository/ItemRepositoryImpl.kt`, `ShoppingItemRepositoryImpl.kt` |
| DAO | `S/data/local/dao/ShoppingItemDao.kt` (items, list_items, supermarket_items y purchases) |
| Reglas puras | `S/domain/item/SharedBoughtState.kt` (`withSharedBoughtState`, `boughtItemIds`) |
| Casos de uso | `S/domain/usecase/item/` (ver tabla abajo) |
| Pestaña Elementos | `S/presentation/items/AllItemsScreen.kt`, `AllItemsViewModel.kt`, `components/ItemTile.kt` |
| Detalle de elemento | `S/presentation/itemdetail/` (`ItemDetailScreen/ViewModel/UiState`, `ItemForecast.kt`, `PurchaseDateFormat.kt`, `components/PurchasesSheet.kt` con `PurchaseRow` reutilizable) |
| Valor nutricional (Open Food Facts) | `S/domain/model/NutritionFacts.kt` (`NutritionFacts`, `NutritionProduct`), `S/domain/repository/NutritionRepository.kt` → `S/data/repository/NutritionRepositoryImpl.kt` sobre `S/data/remote/OpenFoodFactsApi.kt`, casos de uso en `S/domain/usecase/nutrition/`, UI en `S/presentation/itemdetail/components/NutritionCard.kt` y `NutritionSearchSheet.kt` |
| Precios (Open Prices) | `S/domain/model/ItemPrice.kt` (`ItemPrice`, `StorePrice`, `SupermarketPrices`), `S/domain/repository/PriceRepository.kt` → `S/data/repository/PriceRepositoryImpl.kt` sobre `S/data/remote/OpenPricesApi.kt`, casos de uso en `S/domain/usecase/price/` (`SearchSupermarketPricesUseCase`, `SearchPriceProductsUseCase`, `SetItemPriceUseCase`), UI en `S/presentation/itemdetail/components/PriceCard.kt` y `PriceSheet.kt` |
| Registros de compra (desde el menú lateral; detalle en skill `registros-y-reposicion`) | `S/presentation/purchases/` (`PurchaseRecordsScreen/ViewModel`, orden `PurchaseRecordsSort`: nombre A–Z/Z–A, más/menos compras; `ItemPurchasesScreen/ViewModel`) |
| Hoja de crear/editar | `S/presentation/detail/components/ItemSheet.kt` (`ItemInput`), `ItemUnitDisplay.kt` (`labelRes`, `quantityPluralsRes`) |
| Orden compartido | `S/presentation/common/NameDateSort.kt` (`NameDateSort`, `comparator`, `SortMenuButton`) |
| Tests | `shared/src/commonTest/.../domain/usecase/ShoppingItemUseCasesTest.kt`, `.../presentation/items/AllItemsViewModelTest.kt`, `.../presentation/purchases/PurchaseRecordsViewModelTest.kt`, `.../presentation/itemdetail/*Test.kt`, fake `InMemoryItems` (implementa `ItemRepository` **y** `ShoppingItemRepository`) |

## Reglas de negocio (no romper)

- **Comprado es del elemento, no de la lista.** `ToggleShoppingItemCheckedUseCase`: al marcar se
  registra `Purchase` **solo** si no estaba comprado en ninguna lista; al desmarcar se desmarca en
  **todas** (`setUnboughtInAllLists`). El historial **no** se borra al desmarcar. Las lecturas
  aplican `withSharedBoughtState` (`GetShoppingItemsUseCase`, `GetAllShoppingItemsUseCase`).
- `AddShoppingItemUseCase`: reutiliza la sugerencia elegida, o un elemento con el mismo nombre
  (sin mayúsculas) que no esté ya en la lista; si no, crea uno. En transacción.
- `SetItemListsUseCase`: deja el elemento en **exactamente** esas listas (entra con 1, pendiente).
- `AddItemsToListUseCase`: ignora cantidades ≤ 0 y no toca los que ya están.
- `UpdateShoppingItemUseCase`: nombre/unidad/categoría son globales; la cantidad es de esa lista.
- `DeleteItemUseCase` borra de todas partes (listas, supermercados, recetas, historial).
- Compras: `GetItemPurchasesUseCase` (de un elemento, recientes primero),
  `GetAllPurchasesUseCase` (todas, Flow), `DeletePurchaseUseCase` (una),
  `DeleteItemPurchasesUseCase` (todas las de un elemento).
- Previsión/recordatorio: `purchaseReminders` (`S/domain/reminder/PurchaseReminders.kt`) con las
  últimas N compras; `GetItemReminderUseCase` funciona aunque las notificaciones estén apagadas.
- Cantidades son `Int`: medio kilo se expresa en `GRAMS`.
- Valor nutricional: se busca en Open Food Facts solo cuando el usuario lo pide (límites de la API).
  Un elemento tiene un producto **general** (`products`) y uno **por cada supermercado donde se
  vende** (`supermarket_items`); un supermercado por sí solo no tiene valores, y quitar el elemento
  de un supermercado borra su producto allí. `LinkItemNutritionUseCase(itemId, supermarketId?, …)`
  no enlaza a un supermercado en el que el elemento no está, relee el producto por código y guarda
  los valores por 100 g (sin red, los del resultado). `suggestedSupermarket` (`domain/nutrition`)
  sugiere el supermercado por las tiendas (`stores`) de Open Food Facts; el usuario decide.
  Mostrar siempre la atribución "Open Food Facts (ODbL)".
- EasyCompra (v16): en la hoja de precio de un supermercado se puede **enlazar** el elemento a un
  producto del catálogo de su cadena (Mercadona, Carrefour, Dia, Lidl, Alimerka; la cadena se busca
  por nombre con `chainOf`, y el producto por nombre con el mismo código de barras primero,
  `searchStoreProducts`). Enlazar (`LinkStoreProductUseCase`) copia precio y, si los hay, valores
  nutricionales del supermercado (conservando la fibra del mismo producto; EasyCompra no la da) y
  marca `priceFromStore`/`nutritionFromStore`. `RefreshStoreProductsUseCase` los actualiza al abrir
  el detalle del elemento o de una receta, **solo** mientras la marca siga a true: escribir un precio,
  elegir uno de Open Prices o enlazar otro producto de Open Food Facts la pone a false y ya no se
  pisa. Sin código de barras (Dia, Lidl, Alimerka) el producto se guarda con el id de EasyCompra
  (`dia_310847`) como código, y `Item.productCodeIn` lo salta. Atribución: "EasyCompra-datos, solo
  uso personal".
- Precio: solo **por supermercado donde se vende** (`supermarket_items`), escrito a mano (fecha de
  hoy), elegido de Open Prices o tomado de EasyCompra. Open Prices se consulta solo al abrir el precio de un supermercado,
  por el código de barras del producto en ese supermercado o, si no hay, el general
  (`Item.productCodeIn`). Sin producto enlazado, la hoja busca productos **por nombre** en Open
  Prices (`/products?product_name__like`, solo los que tienen precios, de cualquier país) y muestra
  los precios del elegido; ese producto **no se guarda** (ni como producto de Open Food Facts ni en
  el precio), así que la próxima vez se vuelve a buscar. Los precios con código son
  **por paquete** (el tamaño sale de `product_quantity` → €/kg); los de categoría (`price_per`
  `KILOGRAM`/`UNIT`) son por kilo o por unidad. La API no filtra por país ni cadena: se separan los
  de la cadena del supermercado por nombre con `isSameStore` (`domain/nutrition`). Atribución
  "Open Prices (ODbL)".

## Pestaña Elementos

Búsqueda, filtros (lista, categoría, supermercado; ver skill `categorias`/`supermercados`),
orden `NameDateSort` (por nombre agrupa por categoría; por fecha no agrupa). En `ItemTile`, un
elemento que está en alguna lista muestra la **etiqueta "En lista"** (`Tag`, no pulsable); si no
está en ninguna, un botón "+" para añadirlo a una lista. Pulsar un elemento abre el **mismo**
`ItemDetailScreen` que desde una lista, con `listId` null (`Screen.ItemDetail(listId = null, …)`;
Koin recibe `NO_LIST` = 0). Sin lista: sin cantidad ni "quitar de la lista"; editar usa
`UpdateItemUseCase` (con supermercados) y la papelera borra el elemento (`DeleteItemUseCase`); la
pantalla se cierra sola al borrarlo, no al quitarlo de todas sus listas.

## Cambios habituales

- Método nuevo en `ItemRepository`/`ShoppingItemRepository` ⇒ implementarlo también en
  `InMemoryItems` y en el `FakeItemRepository` de `TakeDueRemindersUseCaseTest.kt`, o los tests no
  compilan.
- Escrituras múltiples ⇒ `TransactionRunner` en el caso de uso.
- Nueva pantalla con argumentos (p. ej. `itemId`) ⇒ `Screen.kt` + `AppNavHost.kt` + `viewModel { (itemId: Long) -> … }` con parámetros **nombrados** en `ViewModelModule`.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*ShoppingItem*" --tests "*AllItems*" --tests "*Purchase*"
./gradlew :app:assembleDebug
```
