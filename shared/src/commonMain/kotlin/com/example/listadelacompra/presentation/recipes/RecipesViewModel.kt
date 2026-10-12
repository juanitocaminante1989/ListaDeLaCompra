package com.example.listadelacompra.presentation.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.ingredientStatus
import com.example.listadelacompra.domain.recipe.referenceList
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
import kotlin.time.Clock

/** Recipes that take at most this long count as quick. */
const val QUICK_RECIPE_MINUTES = 30

/** Which recipes the recipes screen shows. */
enum class RecipeFilter { ALL, IN_MEAL_PLAN, HAVE_EVERYTHING, QUICK }

/**
 * A recipe with how many of its ingredients are not bought yet in the reference list (null
 * without list) and the days of this week it is planned for.
 */
data class RecipeEntry(
    val recipe: Recipe,
    val missingCount: Int?,
    val plannedDates: List<LocalDate>
)

data class RecipesUiState(
    /** Entries already filtered by [filter] and [searchQuery], sorted by name. */
    val entries: List<RecipeEntry> = emptyList(),
    val totalCount: Int = 0,
    /** How many different recipes this week's diet has. */
    val plannedCount: Int = 0,
    val filter: RecipeFilter = RecipeFilter.ALL,
    val searchQuery: String = ""
) {
    val hasActiveFilters: Boolean get() = filter != RecipeFilter.ALL || searchQuery.isNotBlank()
}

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

    private val referenceItems = combine(getShoppingLists(), getReferenceListId(), getAllShoppingItems()) { lists, savedId, items ->
        val list = referenceList(lists, savedId) ?: return@combine null
        items.filter { it.listId == list.id }.associateBy { it.id }
    }

    private val entries = combine(getRecipes(), getMealPlan(clock.today().startOfWeek()), referenceItems) { recipes, plan, itemsInList ->
        val plannedDates = plan.groupBy({ it.recipeId }, { it.date })
        recipes.map { recipe ->
            RecipeEntry(
                recipe = recipe,
                missingCount = itemsInList?.let { items ->
                    recipe.ingredients.count { ingredientStatus(it.itemId, items) != IngredientStatus.BOUGHT }
                },
                plannedDates = plannedDates[recipe.id].orEmpty()
            )
        }
    }

    val uiState: StateFlow<RecipesUiState> = combine(entries, filter, searchQuery) { all, selectedFilter, query ->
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
            searchQuery = query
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
