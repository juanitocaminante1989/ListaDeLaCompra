---
name: categorias
description: Trabajo en la sección de categorías de la app (Frutas, Lácteos…) - pantalla de categorías de la pestaña Elementos, el filtro por categoría, la agrupación por categoría en listas, elementos y supermercados, la tabla categories y sus casos de uso. Úsala al crear, cambiar, depurar o testear cualquier cosa de categorías.
---

# Categorías

Una categoría agrupa elementos. Cada elemento tiene **cero o una** (`items.categoryId`, nullable).
Se gestionan en la sección **Categorías** de la pestaña Elementos y se usan para agrupar y
filtrar en casi todas las pantallas de colecciones.

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Capa | Fichero |
|------|---------|
| Modelo | `S/domain/model/Category.kt` |
| Repositorio | `S/domain/repository/CategoryRepository.kt` → `S/data/repository/CategoryRepositoryImpl.kt` |
| Persistencia | `S/data/local/entity/CategoryEntity.kt` (índice **único** en `name`), `S/data/local/dao/CategoryDao.kt`, `S/data/mapper/CategoryMapper.kt` |
| Casos de uso | `S/domain/usecase/category/` — `GetCategories` (por nombre), `Create` (devuelve el id existente si el nombre ya existe), `Rename` (se ignora si otro ya tiene ese nombre), `Delete` |
| Pantalla | `S/presentation/categories/CategoriesScreen.kt` (`CategoriesTab`), `CategoriesViewModel.kt`, `components/CategoryCard.kt` |
| Filtro compartido | `S/presentation/common/CategoryFilter.kt`, `S/presentation/common/ItemFilterOptions.kt` |
| Tests | `shared/src/commonTest/.../presentation/categories/CategoriesViewModelTest.kt`, `.../presentation/common/ItemFilterOptionsTest.kt`, fake `InMemoryCategories` en `.../domain/usecase/fakes/InMemoryCatalog.kt` |

## Pantalla de categorías

`CategoriesUiState`: entradas (`CategoryEntry` = categoría + nº de elementos + sus nombres),
búsqueda, orden A–Z/Z–A (`SortOrder` + `SortToggleButton`) y filtro de uso
(`CategoryUsageFilter`: todas / con elementos / vacías). Crear y renombrar con `TextFieldSheet`;
borrar con `ConfirmSheet`.

## Dónde más aparecen

- **Detalle de lista**: vista agrupada por categoría (`ViewMode.BY_CATEGORY`, grupos plegables
  con `GroupHeader`) y chips de filtro.
- **Pestaña Elementos**: chips de categoría siempre visibles; con orden por nombre los elementos se
  agrupan por categoría (`SectionLabel` por grupo).
- **Supermercados**: elementos agrupados por categoría (`SupermarketsUiState.storeGroups`) y el
  editor de supermercado.
- **Ingredientes que faltan** de la dieta: `NeedGroup` por categoría.
- Convención en todas: grupos ordenados por nombre sin distinguir mayúsculas y **"Sin categoría"
  al final** (`Res.string.category_none`).

## Reglas

- Nombres con `trim()`; únicos por índice de la BD (por eso `Create` reutiliza y `Rename` ignora).
- Borrar una categoría deja sus elementos sin categoría (`ON DELETE SET NULL`).
- En `ItemFilterOptions`: un elemento que apunta a una categoría borrada cuenta como "sin
  categoría"; las opciones seleccionadas que se quedan sin elementos se olvidan.
- Los datos iniciales (`files/initial_data.json`) traen 17 categorías **en español** aunque la app
  esté en inglés.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*Categor*" --tests "*ItemFilterOptions*"
./gradlew :app:assembleDebug
```
