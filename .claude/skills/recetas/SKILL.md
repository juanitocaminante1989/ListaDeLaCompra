---
name: recetas
description: Trabajo en la sección de recetas de la app - pestaña Recetas (galería, filtros, receta de hoy, "Faltan N"), detalle de receta (ingredientes contra su lista, añadir faltantes, crear su lista, pasos y lectura en voz alta, planificar), editor de recetas, la lista propia de cada receta (recipe_lists) y sus casos de uso. Úsala al crear, cambiar, depurar o testear cualquier cosa de recetas.
---

# Recetas

Una receta tiene nombre, ingredientes (elementos del catálogo con cantidad), preparación en texto
libre, minutos opcionales y, como mucho, **una lista de la compra propia** (`Recipe.listId`,
tabla `recipe_lists`).

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Qué | Fichero |
|-----|---------|
| Modelo | `S/domain/model/Recipe.kt` (`Recipe`, `RecipeIngredient`, `RecipeIngredientInput`) |
| Repositorio | `S/domain/repository/RecipeRepository.kt` (`setRecipeList`) → `S/data/repository/RecipeRepositoryImpl.kt` |
| Persistencia | `S/data/local/entity/RecipeEntity.kt`, `RecipeIngredientEntity.kt`, `RecipeListEntity.kt`, `RecipeIngredientRow.kt`, `S/data/local/dao/RecipeDao.kt`, `S/data/mapper/RecipeMapper.kt` |
| Reglas puras | `S/domain/recipe/RecipeNeeds.kt` (`ingredientStatus`, `referenceList`, `recipeList`, `notBoughtCount`, `ingredientNeeds`) |
| Casos de uso | `S/domain/usecase/recipe/` — `GetRecipes`, `SaveRecipe`, `CreateRecipeList`, `SetRecipeList`, `DeleteRecipe`, `Get/SetReferenceListId` |
| Pestaña Recetas | `S/presentation/recipes/RecipesScreen.kt` (`RecipesTab`), `RecipesViewModel.kt` (`RecipeEntry`, `RecipeFilter`, `featuredMeal`) |
| Detalle | `S/presentation/recipedetail/RecipeDetailScreen.kt`, `RecipeDetailViewModel.kt`, `CookingSteps.kt`, `components/AddToListSheet.kt`, `IngredientSheet.kt`, `PlanRecipeSheet.kt` |
| Editor | `S/presentation/recipeeditor/RecipeEditorScreen.kt`, `RecipeEditorViewModel.kt` (`IngredientDraft`) |
| UI común | `S/presentation/common/RecipeUi.kt` |
| Voz | `S/presentation/common/TextReader.kt` (expect) — ver skills `android` / `ios` |
| Tests | `shared/src/commonTest/.../domain/recipe/RecipeNeedsTest.kt`, `.../domain/usecase/SaveRecipeUseCaseTest.kt`, `.../presentation/recipedetail/CookingStepsTest.kt`, `.../presentation/recipes/FeaturedMealTest.kt` |

## Qué lista usa cada receta (importante)

- Cada receta se compara con **su propia lista** si la tiene y existe; si no, con la **lista de
  referencia** compartida con la dieta (`reference_list_id`; si no existe, la más reciente). Es
  `recipeList(lists, recipe.listId, savedId)`. **Pestaña y detalle deben usar la misma función**
  para que "Faltan N" coincida.
- En el detalle, elegir otra lista, añadir ingredientes a una lista o "Crear lista" cambian **solo
  la lista de esa receta** (`SetRecipeListUseCase` / `CreateRecipeListUseCase`). **No** tocan
  `SetReferenceListIdUseCase`: eso cambiaría todas las recetas sin lista y la dieta.
- Estados de un ingrediente (`IngredientStatus`): `MISSING` (no está en la lista), `IN_LIST`
  (está sin comprar), `BOUGHT`.
- "Faltan N" de la pestaña = `notBoughtCount` = ingredientes **no comprados** (MISSING + IN_LIST).
  La barra "Añadir a la lista" del detalle cuenta solo `MISSING`. Son dos cifras distintas a
  propósito.

## Reglas de guardado

- `SaveRecipeUseCase`: recorta textos; descarta ingredientes sin nombre o cantidad ≤ 0;
  `prepMinutes` ≤ 0 → null. Cada ingrediente se resuelve a un elemento: `itemId` → ese; si no, por
  nombre; si no existe, se **crea** con unidad, categoría y supermercados. Un elemento existente
  **solo toma la unidad**. Dos ingredientes que acaban en el mismo elemento: gana el último.
- Receta **nueva** ⇒ se crea su lista (`CreateRecipeListUseCase`): ingredientes ya comprados en
  otra lista entran marcados **sin** registrar compra.
- Al editar, si la receta está planificada desde hoy, el editor pregunta si quitarla de la dieta
  (`GetUpcomingPlanUseCase`, `RemoveRecipeFromMealPlanUseCase`).
- Borrar receta: se van ingredientes, vínculo con su lista y entradas de dieta; **la lista y los
  elementos se conservan**.

## Compartir

Botón de compartir en la cabecera del detalle: texto plano con nombre, minutos (si hay), **todos**
los ingredientes con su cantidad (comprados o no) y los pasos numerados de `cookingSteps`.
`recipeShareText` en `S/presentation/common/ShareText.kt`; hoja del sistema con
`rememberTextSharer()`.

## Pasos de cocina

`cookingSteps` divide el texto (quita numeración/viñetas, admite "1. … 2. …" en una línea) y
detecta qué ingredientes menciona cada paso (sin acentos, mayúsculas ni plural simple). El modo
cocina lee cada paso con `rememberTextReader()`.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*Recipe*" --tests "*CookingSteps*" --tests "*FeaturedMeal*"
./gradlew :app:assembleDebug
```
