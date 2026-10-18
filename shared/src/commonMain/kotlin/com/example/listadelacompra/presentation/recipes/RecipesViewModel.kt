package com.example.listadelacompra.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.recipe.notBoughtCount
import com.example.listadelacompra.domain.recipe.recipeList
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Recipes that take at most this long count as quick. */
const val QUICK_RECIPE_MINUTES = 30

/** Which recipes the recipes screen shows. */
enum class RecipeFilter { ALL, IN_MEAL_PLAN, HAVE_EVERYTHING, QUICK }

/**
 * A recipe with how many of its ingredients are not bought yet in the list it is compared with
 * (its own, or the reference one while it has none; null when there are no lists) and the days of
 * this week it is planned for.
 */
data class RecipeEntry(
    val recipe: Recipe,
    val missingCount: Int?,
    val plannedDates: List<LocalDate>
)

/** The recipe planned for the [meal] of today that comes next. */
data class TodayRecipe(val entry: RecipeEntry, val meal: MealType)

/** The meal of the day that is coming up at [hour] (0–23). */
fun upcomingMeal(hour: Int): MealType = when {
    hour < 10 -> MealType.BREAKFAST
    hour < 16 -> MealType.LUNCH
    hour < 19 -> MealType.SNACK
    else -> MealType.DINNER
}

/**
 * Which of today's planned meals to feature at [hour]: the first one from the upcoming meal on, or
 * the last one of the day once they are all past. Null when nothing is planned today.
 */
fun featuredMeal(planned: Map<MealType, Long>, hour: Int): MealType? {
    val upcoming = upcomingMeal(hour)
    return planned.keys.filter { it >= upcoming }.minOrNull() ?: planned.keys.maxOrNull()
}

/** What the recipes tab shows. */
data class RecipesUiState(
    /** Entries already filtered by [filter] and [searchQuery], sorted by name. */
    val entries: List<RecipeEntry> = emptyList(),
    val totalCount: Int = 0,
    /** How many different recipes this week's diet has. */
    val plannedCount: Int = 0,
    val filter: RecipeFilter = RecipeFilter.ALL,
    val searchQuery: String = "",
    /** The recipe planned for today's next meal; null when nothing is planned today. */
    val today: TodayRecipe? = null
) {
    val hasActiveFilters: Boolean get() = filter != RecipeFilter.ALL || searchQuery.isNotBlank()
}

/**
 * State and actions of the recipes tab: the recipes with their filter and search, and the one
 * planned for today.
 */
class RecipesViewModel(
    getRecipes: GetRecipesUseCase,
    getMealPlan: GetMealPlanUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getReferenceListId: GetReferenceListIdUseCase,
    clock: Clock
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val filter = MutableStateFlow(RecipeFilter.ALL)

    /** The lists, the reference one and the items of every list, by list id. */
    private val listsState = combine(getShoppingLists(), getReferenceListId(), getAllShoppingItems()) { lists, savedId, items ->
        Triple(lists, savedId, items.groupBy { it.listId }.mapValues { (_, listItems) -> listItems.associateBy { it.id } })
    }

    private val entries = combine(getRecipes(), getMealPlan(clock.today().startOfWeek()), listsState) { recipes, plan, (lists, savedId, itemsByList) ->
        val plannedDates = plan.groupBy({ it.recipeId }, { it.date })
        val all = recipes.map { recipe ->
            // Each recipe is compared with the same list its detail shows.
            val list = recipeList(lists, recipe.listId, savedId)
            RecipeEntry(
                recipe = recipe,
                missingCount = list?.let { notBoughtCount(recipe, itemsByList[it.id].orEmpty()) },
                plannedDates = plannedDates[recipe.id].orEmpty()
            )
        }
        val byId = all.associateBy { it.recipe.id }
        // The first recipe of each meal planned today, of recipes that still exist.
        val today = clock.today()
        val todayMeals = plan
            .filter { it.date == today && it.recipeId in byId }
            .groupBy { it.meal }
            .mapValues { (_, meals) -> meals.first().recipeId }
        val hour = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
        val featured = featuredMeal(todayMeals, hour)?.let { meal -> TodayRecipe(byId.getValue(todayMeals.getValue(meal)), meal) }
        all to featured
    }

    val uiState: StateFlow<RecipesUiState> = combine(entries, filter, searchQuery) { (all, featured), selectedFilter, query ->
        RecipesUiState(
            entries = all
                .filter { entry ->
                    when (selectedFilter) {
                        RecipeFilter.ALL -> true
                        RecipeFilter.IN_MEAL_PLAN -> entry.plannedDates.isNotEmpty()
                        RecipeFilter.HAVE_EVERYTHING -> entry.missingCount == 0
                        RecipeFilter.QUICK -> entry.recipe.prepMinutes?.let { it <= QUICK_RECIPE_MINUTES } == true
                    }
                }
                .filter { entry ->
                    // A recipe also shows when one of its ingredients matches.
                    val text = query.trim()
                    entry.recipe.name.contains(text, ignoreCase = true) ||
                        entry.recipe.ingredients.any { it.name.contains(text, ignoreCase = true) }
                },
            totalCount = all.size,
            plannedCount = all.count { it.plannedDates.isNotEmpty() },
            filter = selectedFilter,
            searchQuery = query,
            today = featured
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterChange(filter: RecipeFilter) {
        this.filter.value = filter
    }

    fun clearFilters() {
        searchQuery.value = ""
        filter.value = RecipeFilter.ALL
    }
}
