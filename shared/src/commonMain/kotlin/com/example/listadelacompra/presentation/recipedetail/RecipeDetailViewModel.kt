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
import com.example.listadelacompra.domain.recipe.ingredientStatus
import com.example.listadelacompra.domain.recipe.referenceList
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.usecase.item.AddItemsToListUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.AddToMealPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.recipe.SetReferenceListIdUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** An ingredient and where it stands in the list it is compared with. */
data class IngredientLine(val ingredient: RecipeIngredient, val status: IngredientStatus)

data class RecipeDetailUiState(
    val isLoaded: Boolean = false,
    /** Null once loaded means the recipe was deleted. */
    val recipe: Recipe? = null,
    /** The ingredients compared with [referenceList]: missing first, then in the list, then bought. */
    val lines: List<IngredientLine> = emptyList(),
    val lists: List<ShoppingList> = emptyList(),
    val referenceList: ShoppingList? = null,
    /** The items of every list, by list id, to know what each list is missing. */
    val listItems: Map<Long, List<ShoppingItem>> = emptyMap(),
    /** When the recipe is planned this week. */
    val plannedEntries: List<MealPlanEntry> = emptyList()
) {
    val missingCount: Int get() = lines.count { it.status == IngredientStatus.MISSING }

    /** The ingredients of the recipe that [listId] doesn't have. */
    fun missingIn(listId: Long): List<RecipeIngredient> {
        val items = listItems[listId].orEmpty().associateBy { it.id }
        return recipe?.ingredients.orEmpty().filter { ingredientStatus(it.itemId, items) == IngredientStatus.MISSING }
    }
}

class RecipeDetailViewModel(
    private val recipeId: Long,
    getRecipes: GetRecipesUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getReferenceListId: GetReferenceListIdUseCase,
    getMealPlan: GetMealPlanUseCase,
    private val setReferenceListId: SetReferenceListIdUseCase,
    private val addItemsToList: AddItemsToListUseCase,
    private val toggleShoppingItemChecked: ToggleShoppingItemCheckedUseCase,
    private val addToMealPlan: AddToMealPlanUseCase,
    private val deleteRecipe: DeleteRecipeUseCase
) : ViewModel() {

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        getRecipes(),
        getShoppingLists(),
        getAllShoppingItems(),
        getReferenceListId(),
        getMealPlan(today().startOfWeek())
    ) { recipes, lists, items, savedId, plan ->
        val recipe = recipes.firstOrNull { it.id == recipeId }
        val list = referenceList(lists, savedId)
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeDetailUiState())

    /** Compares the ingredients with [listId] from now on, here and in the diet. */
    fun selectReferenceList(listId: Long) {
        viewModelScope.launch { setReferenceListId(listId) }
    }

    /** Adds the ingredients [itemIds] of the recipe to [listId], each with the quantity the recipe needs. */
    fun addToList(listId: Long, itemIds: Set<Long>) {
        val ingredients = uiState.value.recipe?.ingredients.orEmpty().filter { it.itemId in itemIds }
        viewModelScope.launch {
            addItemsToList(listId, ingredients.associate { it.itemId to it.quantity })
            // The list just used becomes the one ingredients are compared with.
            setReferenceListId(listId)
        }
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

    /** Plans the recipe for the [meal] of [date]; with [repeatWeekly], for that meal of the same day of every week. */
    fun plan(date: LocalDate, meal: MealType, repeatWeekly: Boolean) {
        viewModelScope.launch { addToMealPlan(date, meal, listOf(recipeId), repeatWeekly) }
    }

    fun delete() {
        viewModelScope.launch { deleteRecipe(recipeId) }
    }
}
