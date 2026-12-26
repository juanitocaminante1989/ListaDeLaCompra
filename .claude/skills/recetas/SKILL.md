---
name: recetas
description: Trabajo en la sección de recetas de la app - pestaña Recetas (galería, filtros, receta de hoy, "Faltan N"), detalle de receta (ingredientes contra su lista, añadir faltantes, crear su lista, pasos y lectura en voz alta, planificar), editor de recetas, la lista propia de cada receta (recipe_lists) y sus casos de uso. Úsala al crear, cambiar, depurar o testear cualquier cosa de recetas.
---

# Recetas

Una receta tiene nombre, ingredientes (elementos del catálogo con cantidad), preparación en texto
libre, minutos opcionales, para cuántas personas es (`servings`, 2 por defecto) y, como mucho, **una lista de la compra propia** (`Recipe.listId`,
tabla `recipe_lists`).

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Qué | Fichero |
|-----|---------|
| Modelo | `S/domain/model/Recipe.kt` (`Recipe`, `RecipeIngredient`, `RecipeIngredientInput`) |
| Repositorio | `S/domain/repository/RecipeRepository.kt` (`setRecipeList`) → `S/data/repository/RecipeRepositoryImpl.kt` |
| Persistencia | `S/data/local/entity/RecipeEntity.kt`, `RecipeIngredientEntity.kt`, `RecipeListEntity.kt`, `RecipeIngredientRow.kt`, `S/data/local/dao/RecipeDao.kt`, `S/data/mapper/RecipeMapper.kt` |
| Reglas puras | `S/domain/recipe/RecipeNeeds.kt` (`ingredientStatus`, `referenceList`, `recipeList`, `notBoughtCount`, `ingredientNeeds`), `S/domain/recipe/RecipeNutrition.kt` (`recipeNutrition`), `S/domain/recipe/RecipeServings.kt` (`scaledQuantity`, `quantityToBuy`, `forServings`, `validServings`) |
| Casos de uso | `S/domain/usecase/recipe/` — `GetRecipes`, `SaveRecipe`, `CreateRecipeList`, `SetRecipeList`, `DeleteRecipe`, `Get/SetReferenceListId` |
| Pestaña Recetas | `S/presentation/recipes/RecipesScreen.kt` (`RecipesTab`), `RecipesViewModel.kt` (`RecipeEntry`, `RecipeFilter`, `featuredMeal`) |
| Detalle | `S/presentation/recipedetail/RecipeDetailScreen.kt`, `RecipeDetailViewModel.kt`, `CookingSteps.kt`, `components/AddToListSheet.kt`, `IngredientSheet.kt`, `PlanRecipeSheet.kt`, `RecipeNutritionCard.kt` |
| Editor | `S/presentation/recipeeditor/RecipeEditorScreen.kt`, `RecipeEditorViewModel.kt` (`IngredientDraft`; `draft` opcional del asistente) |
| Asistente con IA | Modelo `S/domain/model/RecipeDraft.kt` (`RecipeDraft`, `DraftIngredient`, `RecipeGap`); reglas `S/domain/recipe/RecipeDrafts.kt` (`cleaned`, `linkedTo`, `gaps`, `textWithAnswers`); interfaces `S/domain/recipe/RecipeInterpreter.kt`, `RecipeModelStore.kt`; casos de uso `InterpretRecipeText`, `GetRecipeModelState`, `GetRecipeModels`, `SelectRecipeModel`, `DownloadRecipeModel`, `CancelRecipeModelDownload`, `DeleteRecipeModel`; datos `S/data/ai/` (`LlamaRecipeInterpreter`, `RecipePrompt` + `parseRecipeDraft`, `DownloadedRecipeModelStore`, `RecipeModelFile`, `ModelDirectory`, `DeviceMemory`); DI `S/di/AiModule.kt`; UI `S/presentation/recipeassistant/` (`RecipeAssistantScreen`, `RecipeAssistantViewModel`, `RecipeDraftArg`) |
| UI común | `S/presentation/common/RecipeUi.kt`, `Charts.kt` (`BarChart`, `PieChart`), `ServingsStepper.kt`, `QuantityFormat.kt` (`formatQuantity`, `quantityText`) |
| Voz | `S/presentation/common/TextReader.kt` (expect) — ver skills `android` / `ios` |
| Tests | `shared/src/commonTest/.../domain/recipe/RecipeNeedsTest.kt`, `.../domain/recipe/RecipeNutritionTest.kt`, `.../domain/usecase/SaveRecipeUseCaseTest.kt`, `.../presentation/recipedetail/CookingStepsTest.kt`, `.../presentation/recipedetail/NutrientBreakdownTest.kt`, `.../presentation/recipes/FeaturedMealTest.kt`, `.../domain/recipe/RecipeDraftsTest.kt`, `.../domain/usecase/InterpretRecipeTextUseCaseTest.kt`, `.../data/ai/RecipePromptTest.kt`, `.../data/ai/DownloadedRecipeModelStoreTest.kt`, `.../presentation/recipeassistant/RecipeAssistantViewModelTest.kt`, `RecipeDraftArgTest.kt` (fakes `FakeRecipeInterpreter`, `FakeRecipeModelStore`) |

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

## Personas

El editor fija para cuántas personas es la receta (`ServingsStepper`, 1–99). En el detalle, el mismo
selector recalcula para otras personas **sin guardarlo** (`RecipeDetailViewModel.setServings`):
cantidades con hasta un decimal; «Añadir a la lista», marcar un ingrediente que falta y «Crear
lista» usan la cantidad **redondeada hacia arriba** (`IngredientLine.toBuy`, `uiState.toBuy`); la
nutrición se multiplica entera por el factor (`forServings`, unidades y paquetes incluidos).
Compartir usa las cantidades guardadas y dice para cuántas personas son.

## Valor nutricional

`recipeNutrition` suma los valores (por 100 g) de los productos de Open Food Facts de sus elementos:
el **general** o, si no hay, el de uno de sus supermercados (id más bajo). Gramos/kilos escalan;
**unidades y paquetes cuentan 100 g por ingrediente**, sea cual sea la cantidad. Sin producto no
suma. El detalle lo enseña (pestaña Ingredientes, antes de la preparación) en barras o en tarta;
la tarta solo reparte grasas, hidratos, proteínas y fibra (la energía no va en gramos, y saturadas y
azúcares ya están dentro). Se calcula al vuelo: no hay nada guardado en BD.
«Desglosar por ingrediente» reparte un valor cada vez entre los ingredientes con
`RecipeNutrition.byIngredient` y `presentation/recipedetail/NutrientBreakdown.kt` (`nutrientBars`,
`nutrientSlices`: hasta 8 porciones, color fijo por ingrediente; si no caben, 7 mayores + «Otros»).

## Compartir

Botón de compartir en la cabecera del detalle: abre `ShareFormatSheet`.
- Como texto: nombre, minutos (si hay), **todos** los ingredientes con su cantidad (comprados o no) y
  los pasos numerados de `cookingSteps`. `recipeShareText` en `S/presentation/common/ShareText.kt`;
  hoja del sistema con `rememberTextSharer()`.
- En formato de la app: enlace `listadelacompra://` de `ShareRecipeUseCase` (`viewModel.shareLink`),
  enviado como texto (`appLinkShareText`: nombre + enlace) con `rememberTextSharer()`. Quien lo abre la guarda como receta **nueva**, con su lista
  (`SaveSharedRecipeUseCase` → `SaveRecipeUseCase`), desde `Screen.ReceivedShare`.

## Pasos de cocina

`cookingSteps` divide el texto (quita numeración/viñetas, admite "1. … 2. …" en una línea) y
detecta qué ingredientes menciona cada paso (sin acentos, mayúsculas ni plural simple). El modo
cocina lee cada paso con `rememberTextReader()`.

## Receta con IA (asistente)

Botón ✨ en la cabecera de la pestaña Recetas → `Screen.RecipeAssistant`. El usuario escribe la
receta en texto libre y un modelo de lenguaje **que se ejecuta en el móvil** (Llamatik/llama.cpp,
a elegir: Qwen3 4B Instruct 2507 Q4_K_M, ~2,5 GB, por defecto; Qwen3.5 2B Q4_K_M, ~1,3 GB, más ligero, a prueba; o Qwen2.5 7B Instruct Q4_K_M, ~4,7 GB, más preciso y más lento) la convierte en un `RecipeDraft`. **No guarda nada**: el
borrador abre el editor (`Screen.RecipeEditor(draft = …)`, JSON de `encodeRecipeDraft`; el
asistente sale de la pila) y se guarda con las reglas de siempre (`SaveRecipeUseCase`, lista propia…).

- **Modelo**: no viene con la app. La primera vez la pantalla ofrece descargarlo (`RecipeModelStore`);
  la descarga sigue mientras la app esté abierta, va a un `.part` y solo pasa a ser el modelo si
  tiene **exactamente** `RecipeModelFile.sizeBytes`. Se puede borrar desde la pantalla
  (`DeleteRecipeModelUseCase` descarga antes el modelo de memoria).
- **Elegir modelo**: chips encima de la pantalla (`RecipeModelFile.ALL`, `GetRecipeModelsUseCase`,
  `SelectRecipeModelUseCase`), solo mientras se escribe y no hay descarga. Descargar, borrar y el
  estado son del modelo elegido. La elección no se guarda: al arrancar se elige uno descargado que
  quepa en el móvil o, si no, el primero que quepa (el 4B, o el 2B en móviles de 4 GB). El intérprete libera el modelo cargado antes de cargar otro.
- **Memoria**: cada modelo pide `RecipeModelFile.minDeviceMemoryBytes` (4B: 5,5 GB, móviles de
  6 GB; 2B: 3,5 GB estimado, móviles de 4 GB; 7B: 9,5 GB, móviles de 12 GB; los móviles informan algo menos que su RAM nominal). Con menos
  RAM (`DeviceMemory`, de cada `platformModule`) el estado es `NotEnoughMemory`: no se puede
  descargar ni cargar y la pantalla explica por qué. Al arrancar, el almacén borra de la carpeta
  todo lo que no sea un modelo del catálogo que el móvil pueda usar.
- **Salida**: `generateJsonWithContext` con `RecipePrompt.SCHEMA` (llama.cpp lo convierte en
  gramática). El prompt pide `null` para lo que el texto no dice (no inventar), responder en el
  idioma del texto y pasar todo a las 4 unidades (l→kg, ml/cucharadas/tazas→g, «al gusto»→1 ud).
  `parseRecipeDraft` convierte decimales: kilos con decimales → gramos; unidades/paquetes → hacia arriba.
- **Limpieza y catálogo** (`InterpretRecipeTextUseCase`): `cleaned()` (personas 1–99, minutos
  1–9999, cantidades > 0, sin ingredientes repetidos) y `linkedTo(items)`, para que guardar no cree
  duplicados. Solo **enlaza lo seguro** (`itemFor`): mismo nombre ignorando mayúsculas, acentos y
  plural («s», «es», nuez/nueces, -y/-ies) o, si hay **un único** candidato, que difiera solo en
  calificativos inocuos («maduro», «grande», «pequeño», «mediano» y en inglés). El enlazado toma el
  nombre del elemento y, si no traía unidad, su unidad.
- **Sugerencias** (`suggestedItemsFor`, hasta 3): elementos cuyo nombre es el principio o el final
  del leído, o al revés («Tomate frito»/«Tomate»; el final no cuenta tras «de», «con»…). El
  ingrediente queda como nuevo y el editor pregunta «¿«X» es «Y»?» (Sí/No). Sin contestar, se
  guarda como nuevo. Un elemento nunca absorbe dos ingredientes con nombres distintos.
  Al añadir o renombrar a mano en el editor solo se enlaza por nombre (`itemNamed`: mayúsculas,
  acentos y plural); lo demás, calificativos incluidos, se pregunta.
- **Preguntas** (`gaps`, en este orden): nombre, ingredientes, cantidades (nombra los que no la
  tienen), personas, minutos, pasos. Las respuestas, en palabras del usuario, se añaden al texto
  (`textWithAnswers`, «Additional information») y el modelo **vuelve a leerlo todo**. Lo que se deja
  en blanco no se vuelve a preguntar. Sin huecos (o con «Revisar en el editor») se abre el editor.
- **Editor con borrador**: personas sin dato → 2; ingrediente sin cantidad → 1; sin unidad → unidades.
- Requisitos: Android `minSdk 26` e iOS 16.6 (Llamatik). La descarga en iOS se corta si la app pasa
  a segundo plano un rato (no usa sesión de fondo).

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*Recipe*" --tests "*CookingSteps*" --tests "*FeaturedMeal*"
./gradlew :shared:testAndroidHostTest --tests "*KoinGraph*"
./gradlew :app:assembleDebug
```
