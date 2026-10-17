package com.example.listadelacompra.presentation.missing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.recipe.IngredientNeed
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.ingredientNeeds
import com.example.listadelacompra.domain.recipe.referenceList
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.AddItemsToListUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.mealplan.GetMealPlanUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipesUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetReferenceListIdUseCase
import com.example.listadelacompra.domain.usecase.recipe.SetReferenceListIdUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** The needs of one category; [categoryName] is null for items without category, which go last. */
data class NeedGroup(val categoryName: String?, val needs: List<IngredientNeed>)

/** How the needs are shown: under the recipes that need them, or item by item by status. */
enum class MissingView { BY_RECIPE, BY_INGREDIENT }

/** What the missing ingredients screen shows. */
data class MissingIngredientsUiState(
    val weekStart: LocalDate,
    val isLoaded: Boolean = false,
    val lists: List<ShoppingList> = emptyList(),
    val referenceList: ShoppingList? = null,
    /** Whether the week has any planned recipe. */
    val hasPlannedRecipes: Boolean = false,
    val status: IngredientStatus = IngredientStatus.MISSING,
    /** The needs with [status], grouped by category. */
    val groups: List<NeedGroup> = emptyList(),
    /** How many needs there are with each status. */
    val counts: Map<IngredientStatus, Int> = emptyMap(),
    /** Missing items the user unchecked, so they won't be added. */
    val unchecked: Set<Long> = emptySet(),
    val view: MissingView = MissingView.BY_RECIPE,
    /** Every need of the week under the recipes that need it, for [MissingView.BY_RECIPE]. */
    val byRecipe: List<RecipeNeedGroup> = emptyList(),
    /** Every item missing from the list, whatever [status] is shown. */
    val missingNeeds: List<IngredientNeed> = emptyList()
) {
    /** Missing items that will be added to the list. */
    val checkedMissing: List<IngredientNeed>
        get() = missingNeeds.filterNot { it.itemId in unchecked }
}

/** What the recipes of the week starting on [weekStart] need, compared with the reference list. */
class MissingIngredientsViewModel(
    private val weekStart: LocalDate,
    getMealPlan: GetMealPlanUseCase,
    getRecipes: GetRecipesUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getReferenceListId: GetReferenceListIdUseCase,
    getCategories: GetCategoriesUseCase,
    private val setReferenceListId: SetReferenceListIdUseCase,
    private val addItemsToList: AddItemsToListUseCase
) : ViewModel() {

    /** The tab the user is on; null until the first needs load and the starting tab is chosen. */
    private val status = MutableStateFlow<IngredientStatus?>(null)
    private val unchecked = MutableStateFlow(emptySet<Long>())
    private val view = MutableStateFlow(MissingView.BY_RECIPE)

    private val needs = combine(
        getMealPlan(weekStart),
        getRecipes(),
        getShoppingLists(),
        getAllShoppingItems(),
        getReferenceListId()
    ) { entries, recipes, lists, items, savedId ->
        val list = referenceList(lists, savedId)
        val planned = entries.filter { entry -> recipes.any { it.id == entry.recipeId } }
        Triple(lists to list, planned.isNotEmpty(), ingredientNeeds(planned, recipes, items.filter { it.listId == list?.id }))
    }

    private val selection = combine(status, unchecked, view, ::Triple)

    init {
        // The starting tab is chosen once, so it doesn't jump when the missing items get added.
        viewModelScope.launch {
            val (_, _, firstNeeds) = needs.first()
            status.compareAndSet(null, startingStatus(firstNeeds))
        }
    }

    val uiState: StateFlow<MissingIngredientsUiState> = combine(needs, getCategories(), selection) {
            (listInfo, hasPlanned, allNeeds), categories, (chosenStatus, uncheckedIds, chosenView) ->
        val (lists, list) = listInfo
        val selectedStatus = chosenStatus ?: startingStatus(allNeeds)
        val categoryNames = categories.associate { it.id to it.name }
        val shown = allNeeds.filter { it.status == selectedStatus }
        MissingIngredientsUiState(
            weekStart = weekStart,
            isLoaded = true,
            lists = lists,
            referenceList = list,
            hasPlannedRecipes = hasPlanned,
            status = selectedStatus,
            groups = shown
                .groupBy { need -> need.categoryId?.let(categoryNames::get) }
                .map { (name, needs) -> NeedGroup(name, needs) }
                .sortedWith(compareBy<NeedGroup> { it.categoryName == null }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.categoryName.orEmpty() }),
            counts = IngredientStatus.entries.associateWith { option -> allNeeds.count { it.status == option } },
            unchecked = uncheckedIds,
            view = chosenView,
            byRecipe = needsByRecipe(allNeeds),
            missingNeeds = allNeeds.filter { it.status == IngredientStatus.MISSING }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MissingIngredientsUiState(weekStart = weekStart))

    fun onViewChange(view: MissingView) {
        this.view.value = view
    }

    fun onStatusChange(status: IngredientStatus) {
        this.status.value = status
    }

    /**
     * Missing items first; but when nothing is missing and some items are in the list still
     * to buy, those, since they are what keeps the week from being covered.
     */
    private fun startingStatus(needs: List<IngredientNeed>): IngredientStatus =
        if (needs.none { it.status == IngredientStatus.MISSING } && needs.any { it.status == IngredientStatus.IN_LIST }) {
            IngredientStatus.IN_LIST
        } else {
            IngredientStatus.MISSING
        }

    fun toggleChecked(itemId: Long) {
        unchecked.update { if (itemId in it) it - itemId else it + itemId }
    }

    fun selectReferenceList(listId: Long) {
        unchecked.value = emptySet()
        viewModelScope.launch { setReferenceListId(listId) }
    }

    /** Adds the checked missing items to the reference list, each with what the week needs of it. */
    fun addCheckedToList() {
        val state = uiState.value
        val list = state.referenceList ?: return
        val quantities = state.checkedMissing.associate { it.itemId to it.quantity }
        viewModelScope.launch {
            addItemsToList(list.id, quantities)
            unchecked.value = emptySet()
        }
    }
}
