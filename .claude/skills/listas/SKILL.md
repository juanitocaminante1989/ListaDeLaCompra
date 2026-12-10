---
name: listas
description: Trabajo con las listas de la compra de la app - pestaña Listas (resumen de pendientes, lista destacada/fijada, tarjetas en curso y completadas, ordenación por nombre o fecha, crear/renombrar/borrar), detalle de una lista (búsqueda, orden, filtros comprado/pendiente, categoría y supermercado, vista plana o por categoría, añadir/editar/marcar/quitar elementos, marcar todo) y sus casos de uso. Úsala al crear, cambiar, depurar o testear cualquier cosa de listas.
---

# Listas de la compra

Una lista es un nombre y una fecha de creación (`ShoppingList`: `id`, `name`, `createdAt` epoch
millis). Sus elementos se enlazan por `list_items` (cantidad + comprado por lista). Lo relativo al
elemento en sí (catálogo, "comprado" compartido, historial) está en la skill `elementos`.

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Qué | Fichero |
|-----|---------|
| Modelo | `S/domain/model/ShoppingList.kt`, `ShoppingItem.kt` |
| Repositorios | `S/domain/repository/ShoppingListRepository.kt` → `S/data/repository/ShoppingListRepositoryImpl.kt` (fecha con el `Clock` inyectado); `ShoppingItemRepository.kt` (elementos en listas) |
| Persistencia | `S/data/local/entity/ShoppingListEntity.kt`, `ListItemEntity.kt`, `S/data/local/dao/ShoppingListDao.kt` (devuelve las listas más recientes primero), `ShoppingItemDao.kt`, `S/data/mapper/ShoppingListMapper.kt` |
| Casos de uso de listas | `S/domain/usecase/list/` — `GetShoppingLists`, `Create` (trim, devuelve id), `Rename`, `Delete` (los elementos se conservan), `Get/SetPinnedListId` |
| Casos de uso de sus elementos | `S/domain/usecase/item/` — `GetShoppingItems(listId)`, `GetAllShoppingItems`, `AddShoppingItem`, `UpdateShoppingItem`, `ToggleShoppingItemChecked`, `SetAllShoppingItemsChecked`, `RemoveShoppingItem`, `AddItemsToList` |
| Pestaña Listas | `S/presentation/lists/ShoppingListsScreen.kt` (`ShoppingListsTab`, hoja de pendientes), `ShoppingListsViewModel.kt`, `ShoppingListsUiState.kt` (`ShoppingListEntry`, `shoppingListEntries`), `components/ShoppingListTiles.kt` (`FeaturedListTile`, `ListTile`, `CompletedListRow`, menú ⋮) |
| Detalle de lista | `S/presentation/detail/ShoppingListDetailScreen.kt`, `ShoppingListDetailViewModel.kt`, `ShoppingListDetailUiState.kt` (`CategoryGroup`), `CheckedFilter.kt`, `components/ShoppingItemRow.kt` (`RoundCheck`), `ItemSheet.kt` (`ItemInput`), `ItemUnitDisplay.kt` |
| Comunes | `S/presentation/common/NameDateSort.kt` (orden de la pestaña), `SortOrder.kt` (A–Z/Z–A del detalle), `ItemFilterOptions.kt`, `ProgressRing.kt`, `ListRow.kt` (`ListRow`, `GroupHeader`) |
| Tests | `shared/src/commonTest/.../presentation/lists/ShoppingListsUiStateTest.kt`, `ShoppingListEntryTest.kt`, `.../presentation/detail/ShoppingListDetailViewModelTest.kt`, `.../domain/usecase/CreateShoppingListUseCaseTest.kt`, `ShoppingItemUseCasesTest.kt`, `.../data/mapper/ShoppingListMapperTest.kt`; fakes `InMemoryShoppingLists` (`fakes/InMemoryCatalog.kt`) e `InMemoryItems` |

## Pestaña Listas

- Cabecera: menú, botón de orden (`SortMenuButton` con `NameDateSort`: nombre A–Z/Z–A, más
  recientes, más antiguas; por defecto más recientes; solo si hay más de una lista; **no se
  guarda**, vive en el VM) y el titular "Te quedan N cosas por comprar en M listas" (N = productos **distintos** pendientes:
  uno que está en varias listas cuenta una vez; `pendingTotal`).
- `ShoppingListsUiState` (listas ya ordenadas):
  - `featured`: la **fijada** (aunque no tenga pendientes) o, si no hay, la primera con pendientes.
    El id fijado puede apuntar a una lista borrada (entonces no coincide con ninguna).
  - `inProgress`: resto de listas no completas (incluidas las vacías) → tarjetas en 2 columnas.
  - `completed`: listas con elementos y todo comprado (`isComplete`) → filas finas al final.
    En curso y completadas van **siempre separadas**; cada grupo en el orden elegido.
- `ShoppingListEntry`: `itemCount`, `checkedCount`, `pendingItems` (vista previa de máx. 5;
  `canOpenPendingSheet` si hay más). Comprado se cuenta con `boughtItemIds` de **todas** las
  listas (comprado es compartido).
- Menú ⋮ de cada lista: ver pendientes, fijar/desfijar, modificar (renombrar con
  `TextFieldSheet`), eliminar (`ConfirmSheet`). Crear: botón central del dock → `creating`.

## Detalle de una lista

`ShoppingListDetailViewModel(listId)`: búsqueda (también por nombre de categoría), orden A–Z/Z–A,
`CheckedFilter` (todos/pendientes/comprados), filtros de categoría y supermercado (chips plegables),
`ViewMode` FLAT o BY_CATEGORY (se guarda en ajustes: `items_view_mode`), grupos plegables que se
abren al buscar y se cierran al limpiar, sugerencias de elementos del catálogo que no están en la
lista, crear categoría o supermercado desde la hoja del elemento, marcar todo/desmarcar todo.
Pulsar un elemento abre `Screen.ItemDetail(listId, itemId)`.

**Total de lo pendiente**: la barra inferior muestra `uiState.pendingTotal` (`ListTotal`, de
`pendingTotal` en `domain/price/ListPrice.kt`) junto al progreso, solo si algún pendiente tiene
precio, con "(N sin precio)" si faltan. Reglas en `docs/04-dominio-y-reglas.md`.
Cada fila muestra sus precios (`uiState.prices`, componente común `ItemPrices` en el slot `below`
de `ListRow`); la pantalla Elementos hace lo mismo con `ItemEntry.prices` en `ItemTile`.

**Compartir** (menú ⋮, "Compartir pendientes"): abre `ShareFormatSheet` para elegir formato. Ambos
envían solo lo **pendiente** (`uiState.pendingItems`: todos los no comprados por nombre, **sin**
aplicar búsqueda ni filtros); desactivado si no queda nada.
- Como texto: `shoppingListShareText` (`S/presentation/common/ShareText.kt`) con `rememberTextSharer()`.
- En formato de la app: enlace `listadelacompra://` de `ShareListUseCase` (`viewModel.pendingShareLink`),
  enviado como texto (`appLinkShareText`: nombre + enlace) con `rememberTextSharer()`. Quien lo abre lo añade desde `Screen.ReceivedShare` a una lista nueva
  o existente (`AddSharedListUseCase`; ver `docs/04-dominio-y-reglas.md`).
- Se comparte en un `LaunchedEffect` cuando la hoja ya se ha cerrado (en iOS no se ve sobre una que se cierra).

## Reglas

- Borrar una lista: se van sus `list_items` y su vínculo `recipe_lists`; los **elementos se
  conservan** y sus compras quedan con `listId = NULL` ("Lista borrada").
- Marcar en una lista = comprado en todas; desmarcar = pendiente en todas (skill `elementos`).
- Cantidad por lista, entera; nombre/unidad/categoría son del elemento (globales).
- Una receta puede tener su lista (`recipe_lists`) y la dieta usa una lista de referencia
  (`reference_list_id`): ver skills `recetas` y `dieta` antes de cambiar cómo se borran o crean listas.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*ShoppingList*" --tests "*ShoppingItem*"
./gradlew :app:assembleDebug
```
