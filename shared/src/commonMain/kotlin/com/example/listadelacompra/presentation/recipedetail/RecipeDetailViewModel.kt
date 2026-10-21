package com.example.listadelacompra.presentation.recipedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.model.ShareFile
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.RecipeNutrition
import com.example.listadelacompra.domain.recipe.ingredientStatus
import com.example.listadelacompra.domain.recipe.recipeList
import com.example.listadelacompra.domain.recipe.recipeNutrition
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.usecase.item.AddItemsToListUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.AddToMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveFromMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.StopRecurringMealUseCase
import com.example.listadelacompra.domain.usecase.recipe.CreateRecipeListUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.recipe.SetRecipeListUseCase
import com.example.listadelacompra.domain.usecase.share.ShareRecipeUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** A meal of a day the recipe can be planned for. */
data class PlanSlot(val date: LocalDate, val meal: MealType)

/**
 * Takes the planned [entry] out of the diet. When it repeats every week, [stopRepeating] stops
 * repeating it from its day on instead of taking out only that day.
 */
data class PlanRemoval(val entry: MealPlanEntry, val stopRepeating: Boolean = false)

/** The days of the week starting on [weekStart] the recipe is planned for. */
data class PlanWeek(val weekStart: LocalDate, val entries: List<MealPlanEntry>)

/** An ingredient and where it stands in the list it is compared with. */
data class IngredientLine(val ingredient: RecipeIngredient, val status: IngredientStatus)

/** What the recipe detail shows. */
data class RecipeDetailUiState(
    val isLoaded: Boolean = false,
    /** Null once loaded means the recipe was deleted. */
    val recipe: Recipe? = null,
    /** The ingredients compared with [referenceList]: missing first, then in the list, then bought. */
    val lines: List<IngredientLine> = emptyList(),
    val lists: List<ShoppingList> = emptyList(),
    /** The recipe's own list, or the one shared with the diet while it has none. */
    val referenceList: ShoppingList? = null,
    /** The items of every list, by list id, to know what each list is missing. */
    val listItems: Map<Long, List<ShoppingItem>> = emptyMap(),
    /** When the recipe is planned this week. */
    val plannedEntries: List<MealPlanEntry> = emptyList(),
    /** The nutrition values of the whole recipe, from those of its ingredients' items. */
    val nutrition: RecipeNutrition? = null
) {
    val missingCount: Int get() = lines.count { it.status == IngredientStatus.MISSING }

    /** The ingredients of the recipe that [listId] doesn't have. */
    fun missingIn(listId: Long): List<RecipeIngredient> {
        val items = listItems[listId].orEmpty().associateBy { it.id }
        return recipe?.ingredients.orEmpty().filter { ingredientStatus(it.itemId, items) == IngredientStatus.MISSING }
    }
}

/**
 * State and actions of the recipe [recipeId]: compares its ingredients with its own list (or the
 * one shared with the diet while it has none), adds them to a list, plans it in the diet and
 * deletes it, and adds up its nutrition values. Choosing a list here only changes this recipe's list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecipeDetailViewModel(
    private val recipeId: Long,
    getRecipes: GetRecipesUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getReferenceListId: GetReferenceListIdUseCase,
    getItems: GetItemsUseCase,
    private val getMealPlan: GetMealPlanUseCase,
    private val setRecipeList: SetRecipeListUseCase,
    private val addItemsToList: AddItemsToListUseCase,
    private val createRecipeList: CreateRecipeListUseCase,
    private val toggleShoppingItemChecked: ToggleShoppingItemCheckedUseCase,
    private val addToMealPlan: AddToMealPlanUseCase,
    private val removeFromMealPlan: RemoveFromMealPlanUseCase,
    private val stopRecurringMeal: StopRecurringMealUseCase,
    private val deleteRecipe: DeleteRecipeUseCase,
    private val shareRecipe: ShareRecipeUseCase,
    clock: Clock
) : ViewModel() {

    /** The first day of the current week, where planning the recipe starts. */
    val thisWeekStart: LocalDate = clock.today().startOfWeek()

    private val planWeekStart = MutableStateFlow(thisWeekStart)

    /** When the recipe is planned in the week shown while planning it. */
    val planWeek: StateFlow<PlanWeek?> = planWeekStart
        .flatMapLatest { start -> getMealPlan(start).map { plan -> PlanWeek(start, plan.filter { it.recipeId == recipeId }) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        getRecipes(),
        getShoppingLists(),
        getAllShoppingItems(),
        getReferenceListId(),
        getMealPlan(thisWeekStart)
    ) { recipes, lists, items, savedId, plan ->
        val recipe = recipes.firstOrNull { it.id == recipeId }
        val list = recipeList(lists, recipe?.listId, savedId)
        val itemsByList = items.groupBy { it.listId }
        val itemsInList = itemsByList[list?.id].orEmpty().associateBy { it.id }
        RecipeDetailUiState(
            isLoaded = true,
            recipe = recipe,
            lines = recipe?.ingredients.orEmpty()
                .map { IngredientLine(it, ingredientStatus(it.itemId, itemsInList)) }
                .sortedBy { it.status.ordinal },
            lists = lists,
            referenceList = list,
            listItems = itemsByList,
            plannedEntries = plan.filter { it.recipeId == recipeId }
        )
    }.combine(getItems()) { state, items ->
        val recipe = state.recipe ?: return@combine state
        state.copy(nutrition = recipeNutrition(recipe.ingredients, items.associateBy { it.id }))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeDetailUiState())

    /** The file to share the recipe in the app's own format; null until it's loaded. */
    suspend fun shareFile(): ShareFile? = uiState.value.recipe?.let { shareRecipe(it) }

    /** Makes [listId] this recipe's list, the one its ingredients are compared with. */
    fun selectReferenceList(listId: Long) {
        viewModelScope.launch { setRecipeList(recipeId, listId) }
    }

    /** Adds the ingredients [itemIds] of the recipe to [listId], each with the quantity the recipe needs. */
    fun addToList(listId: Long, itemIds: Set<Long>) {
        val ingredients = uiState.value.recipe?.ingredients.orEmpty().filter { it.itemId in itemIds }
        viewModelScope.launch {
            addItemsToList(listId, ingredients.associate { it.itemId to it.quantity })
            // The list just used becomes this recipe's list.
            setRecipeList(recipeId, listId)
        }
    }

    /** Creates the shopping list of a recipe that has none, with its ingredients. */
    fun createList() {
        val recipe = uiState.value.recipe?.takeIf { it.listId == null } ?: return
        // The new list becomes the recipe's own list, so it is the one ingredients are compared with.
        viewModelScope.launch { createRecipeList(recipe.id, recipe.name, recipe.ingredients.associate { it.itemId to it.quantity }) }
    }

    /**
     * Marks the ingredient [itemId] as bought or not in the reference list. If the list doesn't
     * have it, it is added first with the quantity the recipe needs.
     */
    fun setBought(itemId: Long, bought: Boolean) {
        val state = uiState.value
        val list = state.referenceList ?: return
        val line = state.lines.firstOrNull { it.ingredient.itemId == itemId } ?: return
        viewModelScope.launch {
            if (line.status == IngredientStatus.MISSING) {
                if (!bought) return@launch
                addItemsToList(list.id, mapOf(itemId to line.ingredient.quantity))
            }
            toggleShoppingItemChecked(list.id, itemId, bought)
        }
    }

    /** Shows, while planning the recipe, the week starting on [weekStart]. */
    fun showPlanWeek(weekStart: LocalDate) {
        planWeekStart.value = weekStart
    }

    /**
     * Plans the recipe for the [added] meals (with [repeatWeekly], for those meals of the same day
     * of every week) and applies the [removed] ones.
     */
    fun updatePlan(added: Set<PlanSlot>, repeatWeekly: Boolean, removed: Collection<PlanRemoval>) {
        viewModelScope.launch {
            removed.forEach { (entry, stopRepeating) ->
                val recurringId = entry.recurringId
                if (stopRepeating && recurringId != null) stopRecurringMeal(recurringId, entry.date) else removeFromMealPlan(entry)
            }
            added.forEach { addToMealPlan(it.date, it.meal, listOf(recipeId), repeatWeekly) }
        }
    }

    fun delete() {
        viewModelScope.launch { deleteRecipe(recipeId) }
    }
}
