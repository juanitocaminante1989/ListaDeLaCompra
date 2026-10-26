---
name: supermercados
description: Trabajo en la sección de supermercados de la app (dónde se compra cada elemento) - pantalla de supermercados de la pestaña Elementos, su editor, el filtro por supermercado, la tabla supermarket_items y sus casos de uso. Úsala al crear, cambiar, depurar o testear cualquier cosa de supermercados.
---

# Supermercados

Un supermercado es un nombre y el conjunto de elementos que vende (relación N:M con `products`).
Se gestiona en la sección **Supermercados** de la pestaña Elementos (`ItemSectionTabs`:
Elementos | Categorías | Supermercados), y sus nombres aparecen como etiquetas y filtros en el
detalle de lista y en la pestaña de elementos.

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Capa | Fichero |
|------|---------|
| Modelo | `S/domain/model/Supermarket.kt` (`id`, `name`, `itemIds: Set<Long>`) |
| Repositorio | `S/domain/repository/SupermarketRepository.kt` → `S/data/repository/SupermarketRepositoryImpl.kt` |
| Persistencia | `S/data/local/entity/SupermarketEntity.kt`, `SupermarketItemEntity.kt`, `S/data/local/dao/SupermarketDao.kt`, `S/data/mapper/SupermarketMapper.kt` |
| Casos de uso | `S/domain/usecase/supermarket/` — `Get`, `Create(name, itemIds)`, `Update(id, name, itemIds)`, `Delete` |
| Pantalla | `S/presentation/supermarkets/SupermarketsScreen.kt` (`SupermarketsTab`), `SupermarketsViewModel.kt` |
| Editor (solo crear) | `S/presentation/supermarkets/components/SupermarketEditor.kt` |
| Filtro compartido | `S/presentation/common/SupermarketFilter.kt`, `S/presentation/common/ItemFilterOptions.kt` |
| Tests | `shared/src/commonTest/.../presentation/supermarkets/SupermarketsViewModelTest.kt`, `.../domain/usecase/CreateSupermarketUseCaseTest.kt`, `.../data/mapper/SupermarketMapperTest.kt`, fakes en `.../domain/usecase/fakes/InMemoryCatalog.kt` (`InMemorySupermarkets`) |

## Cómo funciona la pantalla

- Carrusel de tarjetas con los supermercados (por nombre); el seleccionado se rellena con
  `primary`. Si el seleccionado se borra, se cae al primero.
- Debajo, pestañas segmentadas "Añadidos (N) / No añadidos (N)", buscador, y los elementos
  **agrupados por categoría** (`SupermarketsUiState.storeGroups`: categorías por nombre,
  "Sin categoría" al final). Cada fila tiene un botón que añade el elemento al supermercado o lo
  quita (`toggleItem`).
- **Renombrar se hace en la propia pantalla**: el botón "Modificar" (junto a "Eliminar", ambos a la vista bajo el carrusel, sin
  menú ⋮) cambia la cabecera por un
  `RenameField` (campo enfocado + cancelar/guardar) → `SupermarketsViewModel.rename(id, name)`,
  que conserva los `itemIds`. El estado `renaming` se reinicia al cambiar de supermercado.
- **Crear** sí abre `SupermarketEditor` (pantalla completa con nombre y elementos agrupados por
  categoría). Sus parámetros `initialName`/`initialItemIds` existen pero ya no se usan para editar.

## Reglas

- Nombres con `trim()` en los casos de uso. No hay nombre único (a diferencia de categorías).
- Borrar un supermercado borra sus vínculos (`supermarket_items` CASCADE); los elementos quedan.
- Borrar un elemento lo saca de todos los supermercados (CASCADE).
- Cada fila de `supermarket_items` guarda el producto de Open Food Facts del elemento **en ese
  supermercado** (valor nutricional) y su **precio** allí (v15). Un supermercado por sí solo no
  tiene valores ni precios. Quitar el elemento del supermercado (editarlo, editar el supermercado o
  borrarlo) borra ese producto y ese precio.
  Los vínculos que se mantienen no lo pierden, porque se insertan con `IGNORE`: nunca uses
  `REPLACE` en `supermarket_items`.
- En filtros (`ItemFilterOptions`): un supermercado borrado se ignora; un elemento en varios
  supermercados pasa si **alguno** está seleccionado; existe la opción "sin supermercado".
- `UpdateSupermarketUseCase` deja el supermercado con **exactamente** esos `itemIds`: para
  cambiar solo el nombre, pasa los `itemIds` actuales (como hace `rename`).

## Cambios habituales

- Nuevo dato del supermercado ⇒ seguir la receta A de `docs/08-guia-de-contribucion.md`
  (modelo, entidad, **migración**, DAO, mapper, `BackupData`/`BackupMapper`, caso de uso, VM, UI).
- Textos nuevos en `composeResources/values/strings.xml` **y** `values-en/strings.xml`.
- Lógica de agrupado/filtrado testeable: ponla en el `UiState` o en el VM y testéala en
  `SupermarketsViewModelTest` con `InMemoryItems` + `InMemoryCategories` + `InMemorySupermarkets`.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*Supermarket*"
./gradlew :app:assembleDebug
```
