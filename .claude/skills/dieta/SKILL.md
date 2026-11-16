---
name: dieta
description: Trabajo en la dieta semanal de la app - pestaña Dieta (agenda lunes-domingo, recetas por día y comida, añadir recetas), repeticiones semanales y omisiones, planificar desde el detalle de receta, la pantalla de ingredientes que faltan para la semana y la lista de referencia. Úsala al crear, cambiar, depurar o testear cualquier cosa de la dieta o el plan de comidas.
---

# Dieta (plan semanal)

La semana va de **lunes a domingo**. Cada entrada es "receta X en la comida Y (`MealType`:
`BREAKFAST/LUNCH/SNACK/DINNER`) del día Z". Hay dos conceptos y dos tablas:

| Concepto | Tabla | Ejemplo |
|----------|-------|---------|
| Plan puntual | `meal_plan` (índice único `date, meal, recipeId`) | "el martes 21, comida: lentejas" |
| Repetición semanal | `meal_plan_recurring` (`dayOfWeek` 1=lun…7=dom, `startDate`, `endDate?`) + `meal_plan_recurring_skips` | "todos los martes, comida: lentejas, desde el 21" |

⚠️ Fechas de calendario = **días desde 1970-01-01** (`LocalDate.toEpochDays()`), no millis. En
navegación también viajan como `Long` (`Screen.MissingIngredients(weekStart)`).

Ruta base: `S = shared/src/commonMain/kotlin/com/example/listadelacompra`

## Mapa de ficheros

| Qué | Fichero |
|-----|---------|
| Modelo | `S/domain/model/MealPlan.kt` (`MealPlanEntry` con `recurringId?`, `RecurringMeal`, `MealType`, `UpcomingPlan`) |
| Reglas puras | `S/domain/recipe/Week.kt` (`startOfWeek`, `weekDays`, `endOfWeek`, `Clock.today()`), `MealPlanning.kt` (`mealPlanBetween` expande repeticiones), `RecipeNeeds.kt` (`ingredientNeeds`, `referenceList`) |
| Repositorio | `S/domain/repository/MealPlanRepository.kt` → `S/data/repository/MealPlanRepositoryImpl.kt` (combina entradas + repeticiones + omisiones) |
| Persistencia | `S/data/local/entity/MealPlanEntryEntity.kt`, `RecurringMealEntity.kt`, `RecurringMealSkipEntity.kt`, `S/data/local/dao/MealPlanDao.kt` |
| Casos de uso | `S/domain/usecase/mealplan/` — `GetMealPlan(weekStart)`, `GetMealPlanBetween(from, to)`, `AddToMealPlan`, `RemoveFromMealPlan`, `StopRecurringMeal`, `GetUpcomingPlan`, `RemoveRecipeFromMealPlan` |
| Pestaña Dieta | `S/presentation/mealplan/MealPlanScreen.kt` (`MealPlanTab`), `MealPlanViewModel.kt`, `components/AddRecipesSheet.kt` |
| Qué falta | `S/presentation/missing/MissingIngredientsScreen.kt`, `MissingIngredientsViewModel.kt`, `RecipeNeeds.kt` (agrupado por estado/categoría) |
| Planificar desde receta | `S/presentation/recipedetail/components/PlanRecipeSheet.kt` + `RecipeDetailViewModel.updatePlan` |
| Tests | `shared/src/commonTest/.../domain/recipe/MealPlanningTest.kt`, `WeekTest.kt`, `.../domain/usecase/StopRecurringMealUseCaseTest.kt`, `RemoveRecipeFromMealPlanUseCaseTest.kt`, `.../presentation/missing/RecipeNeedsTest.kt` |

## Reglas

- `AddToMealPlanUseCase`: varias recetas en un día/comida; con `repeatWeekly` crea repetición
  desde ese día. No duplica lo ya planificado.
- `mealPlanBetween`: una repetición no duplica lo que ya hay ese día para la misma receta y comida.
  Las entradas expandidas llevan `recurringId` e `id = 0`.
- `RemoveFromMealPlanUseCase`: quita **una** entrada; si es de una repetición, inserta una omisión
  (la repetición sigue).
- `StopRecurringMealUseCase(recurringId, from)`: si empezó antes, `endDate = from − 1 día`; si no
  había empezado, la borra.
- `RemoveRecipeFromMealPlanUseCase(recipeId, from)`: quita la receta **desde `from` inclusive**
  (días puntuales y repeticiones); lo anterior se conserva.
- Al añadir recetas desde la dieta **no se preselecciona ningún tipo de comida**.
- **Vista calendario**: el botón de la cabecera alterna entre la agenda semanal y un calendario
  mensual (`MealPlanViewModel.isCalendar`, `calendarState`, carga el mes con
  `GetMealPlanBetweenUseCase(from, to)`). Un día con una receta lleva un punto y con más, un punto
  y "+". Al pulsar un día se ven sus recetas debajo, con su botón de añadir. En el calendario se
  ocultan los mosaicos de resumen y «Qué falta», que son de la semana. Al cambiar de vista se
  conserva el día seleccionado. La vista elegida se guarda (`meal_plan_view`, `Get/SetMealPlanViewUseCase`)
  y la pestaña se abre con ella; por defecto, la semana.
- **Lista de referencia**: la dieta (resumen "necesita", `PlannedRecipe.notBoughtCount`, pantalla
  de faltantes) se compara con **una única lista** (`reference_list_id`, `Get/SetReferenceListIdUseCase`).
  Las recetas con lista propia usan la suya en su detalle y en la pestaña Recetas (skill
  `recetas`). Cambiar la lista en la pantalla de faltantes sí cambia la de referencia.
- `ingredientNeeds`: suma cantidades por elemento (receta planificada dos veces cuenta dos), con
  recetas y fechas de origen, por nombre.
- El tiempo siempre por `Clock` inyectado (`clock.today()`); en tests `FakeClock`.

## Verificar

```bash
./gradlew :shared:testAndroidHostTest --tests "*MealPlan*" --tests "*Week*" --tests "*Recurring*" --tests "*RecipeNeeds*"
./gradlew :app:assembleDebug
```
