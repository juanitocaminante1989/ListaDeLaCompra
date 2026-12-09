package com.example.listadelacompra.presentation.recipedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.RecipeNutrition
import com.example.listadelacompra.domain.recipe.forServings
import com.example.listadelacompra.domain.recipe.ingredientStatus
import com.example.listadelacompra.domain.recipe.quantityToBuy
import com.example.listadelacompra.domain.recipe.recipeList
import com.example.listadelacompra.domain.recipe.recipeNutrition
import com.example.listadelacompra.domain.recipe.scaledQuantity
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.recipe.validServings
import com.example.listadelacompra.domain.usecase.store.RefreshStoreProductsUseCase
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
import kotlinx.coroutines.flow.first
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

/**
 * An ingredient and where it stands in the list it is compared with. [quantity] is what it needs
 * for the people chosen, which may have decimals; [ingredient] keeps the recipe's own.
 */
data class IngredientLine(val ingredient: RecipeIngredient, val status: IngredientStatus, val quantity: Double) {
    /** What [quantity] comes to in a list, which only holds whole quantities. */
    val toBuy: Int get() = quantityToBuy(quantity)
}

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
    /** The people the ingredients and nutrition values are worked out for; the recipe's own to start with. */
    val servings: Int = 1,
    /** The nutrition values of the whole recipe for [servings], from those of its ingredients' items. */
    val nutrition: RecipeNutrition? = null
) {
    val missingCount: Int get() = lines.count { it.status == IngredientStatus.MISSING }

    /** The recipe's ingredients with the whole quantity to add to a list for [servings]. */
    val toBuy: List<RecipeIngredient>
        get() {
            val lineByItem = lines.associateBy { it.ingredient.itemId }
            return recipe?.ingredients.orEmpty().map { it.copy(quantity = lineByItem[it.itemId]?.toBuy ?: it.quantity) }
        }

    /** The ingredients of [toBuy] that [listId] doesn't have. */
    fun missingIn(listId: Long): List<RecipeIngredient> {
        val items = listItems[listId].orEmpty().associateBy { it.id }
        return toBuy.filter { ingredientStatus(it.itemId, items) == IngredientStatus.MISSING }
    }
}

/**
 * State and actions of the recipe [recipeId]: compares its ingredients with its own list (or the
 * one shared with the diet while it has none), adds them to a list, plans it in the diet and
 * deletes it, and adds up its nutrition values. Choosing a list here only changes this recipe's list.
 * Ingredients and nutrition values are worked out for the people chosen, which aren't saved: adding
 * ingredients to a list uses those quantities, rounded up. Opening it refreshes the prices and
 * nutrition values of its ingredients linked to EasyCompra products.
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
    refreshStoreProducts: RefreshStoreProductsUseCase,
    clock: Clock
) : ViewModel() {

    init {
        // The ingredients linked to EasyCompra are brought up to date as soon as the recipe opens.
        viewModelScope.launch {
            val recipe = getRecipes().first().firstOrNull { it.id == recipeId } ?: return@launch
            refreshStoreProducts(recipe.ingredients.map { it.itemId })
        }
    }

    /** The first day of the current week, where planning the recipe starts. */
    val thisWeekStart: LocalDate = clock.today().startOfWeek()

    private val planWeekStart = MutableStateFlow(thisWeekStart)

    /** When the recipe is planned in the week shown while planning it. */
    val planWeek: StateFlow<PlanWeek?> = planWeekStart
        .flatMapLatest { start -> getMealPlan(start).map { plan -> PlanWeek(start, plan.filter { it.recipeId == recipeId }) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The people chosen on screen, or null for those the recipe is for. */
    private val chosenServings = MutableStateFlow<Int?>(null)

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
                .map { IngredientLine(it, ingredientStatus(it.itemId, itemsInList), it.quantity.toDouble()) }
                .sortedBy { it.status.ordinal },
            lists = lists,
            referenceList = list,
            listItems = itemsByList,
            plannedEntries = plan.filter { it.recipeId == recipeId }
        )
    }.combine(getItems()) { state, items ->
        val recipe = state.recipe ?: return@combine state
        state.copy(nutrition = recipeNutrition(recipe.ingredients, items.associateBy { it.id }))
    }.combine(chosenServings) { state, chosen ->
        val recipe = state.recipe ?: return@combine state
        val servings = chosen ?: recipe.servings
        state.copy(
            servings = servings,
            lines = state.lines.map { it.copy(quantity = scaledQuantity(it.ingredient.quantity, recipe.servings, servings)) },
            nutrition = state.nutrition?.forServings(recipe.servings, servings)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeDetailUiState())

    /** The link to share [recipe] in the app's own format. */
    suspend fun shareLink(recipe: Recipe): String = shareRecipe(recipe)

    /** Works out the ingredients and nutrition values for [servings] people, kept between 1 and the most allowed. */
    fun setServings(servings: Int) {
        chosenServings.value = validServings(servings)
    }

    /** Makes [listId] this recipe's list, the one its ingredients are compared with. */
    fun selectReferenceList(listId: Long) {
        viewModelScope.launch { setRecipeList(recipeId, listId) }
    }

    /** Adds the ingredients [itemIds] of the recipe to [listId], each with the quantity needed for the people chosen. */
    fun addToList(listId: Long, itemIds: Set<Long>) {
        val ingredients = uiState.value.toBuy.filter { it.itemId in itemIds }
        viewModelScope.launch {
            addItemsToList(listId, ingredients.associate { it.itemId to it.quantity })
            // The list just used becomes this recipe's list.
            setRecipeList(recipeId, listId)
        }
    }

    /** Creates the shopping list of a recipe that has none, with its ingredients for the people chosen. */
    fun createList() {
        val state = uiState.value
        val recipe = state.recipe?.takeIf { it.listId == null } ?: return
        // The new list becomes the recipe's own list, so it is the one ingredients are compared with.
        viewModelScope.launch { createRecipeList(recipe.id, recipe.name, state.toBuy.associate { it.itemId to it.quantity }) }
    }

    /**
     * Marks the ingredient [itemId] as bought or not in the reference list. If the list doesn't
     * have it, it is added first with the quantity needed for the people chosen.
     */
    fun setBought(itemId: Long, bought: Boolean) {
        val state = uiState.value
        val list = state.referenceList ?: return
        val line = state.lines.firstOrNull { it.ingredient.itemId == itemId } ?: return
        viewModelScope.launch {
            if (line.status == IngredientStatus.MISSING) {
                if (!bought) return@launch
                addItemsToList(list.id, mapOf(itemId to line.toBuy))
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
