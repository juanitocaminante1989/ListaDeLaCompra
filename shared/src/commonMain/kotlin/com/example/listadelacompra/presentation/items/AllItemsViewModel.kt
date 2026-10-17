package com.example.listadelacompra.presentation.items

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.CreateItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.domain.usecase.item.SetItemListsUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateItemUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.common.CategoryFilter
import com.example.listadelacompra.presentation.common.ItemFilterOptions
import com.example.listadelacompra.presentation.common.SupermarketFilter
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An item together with the names of the lists, category and supermarkets it belongs to. */
data class ItemEntry(
    val item: Item,
    /** Names of the lists the item is in, sorted; empty for an item without list. */
    val listNames: List<String>,
    val categoryName: String?,
    /** Names of the supermarkets the item is in, sorted (the DAO returns them by name). */
    val supermarketNames: List<String> = emptyList()
)

/** Which items the items screen shows, by the lists they are in. */
sealed interface ListFilter {
    data object All : ListFilter
    data object NoList : ListFilter
    data class Of(val listId: Long) : ListFilter
}

/** What the items screen shows. */
data class AllItemsUiState(
    /**
     * Entries already filtered by [listFilter], [categoryFilter], [supermarketFilter] and
     * [searchQuery], and sorted by [sort].
     */
    val entries: List<ItemEntry> = emptyList(),
    val categories: List<Category> = emptyList(),
    /** Every list, offered when choosing the lists of an item. */
    val allLists: List<ShoppingList> = emptyList(),
    /** Every supermarket, offered when choosing where an item can be bought. */
    val supermarkets: List<Supermarket> = emptyList(),
    /** Lists that have at least one item, offered as filters. */
    val lists: List<ShoppingList> = emptyList(),
    /** Whether some item is in no list, so that filter is offered. */
    val hasItemsWithoutList: Boolean = false,
    val listFilter: ListFilter = ListFilter.All,
    /** Selected category options; empty means all categories. */
    val categoryFilter: Set<CategoryFilter> = emptySet(),
    /** Categories offered by the category filter: those used by some item. */
    val filterCategories: List<Category> = emptyList(),
    /** Whether some item has no category, so that option is offered. */
    val hasUncategorized: Boolean = false,
    /** How many items each category has, by category id (null for no category), ignoring the filters. */
    val categoryCounts: Map<Long?, Int> = emptyMap(),
    /** Selected supermarket options; empty means all supermarkets. */
    val supermarketFilter: Set<SupermarketFilter> = emptySet(),
    /** Supermarkets offered by the supermarket filter: those that have some item. */
    val filterSupermarkets: List<Supermarket> = emptyList(),
    /** Whether some item is in no supermarket, so that option is offered. */
    val hasWithoutSupermarket: Boolean = false,
    /** Whether the filter chips are shown; they start hidden to keep the screen light. */
    val filtersVisible: Boolean = false,
    val searchQuery: String = "",
    val sort: ItemSort = ItemSort.NAME_ASCENDING,
    /** Counts over every item, ignoring filters. */
    val totalCount: Int = 0,
    val listCount: Int = 0
) {
    /** How many of the three filters (list, category, supermarket) are narrowing the items. */
    val activeFilterCount: Int
        get() = listOf(listFilter != ListFilter.All, categoryFilter.isNotEmpty(), supermarketFilter.isNotEmpty())
            .count { it }

    /** Whether the search or any filter may be hiding items. */
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || listFilter != ListFilter.All ||
            categoryFilter.isNotEmpty() || supermarketFilter.isNotEmpty()
}

/** What the user typed and chose to find items, combined with the data to build the state. */
private data class Filters(
    val query: String,
    val sort: ItemSort,
    val list: ListFilter,
    val categories: Set<CategoryFilter>,
    val supermarkets: Set<SupermarketFilter>
)

/** State and actions of the items screen: the whole catalogue with its search, filters and sort. */
class AllItemsViewModel(
    getItems: GetItemsUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getCategories: GetCategoriesUseCase,
    getSupermarkets: GetSupermarketsUseCase,
    private val createItem: CreateItemUseCase,
    private val updateItem: UpdateItemUseCase,
    private val deleteItem: DeleteItemUseCase,
    private val setItemLists: SetItemListsUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sort = MutableStateFlow(ItemSort.NAME_ASCENDING)
    private val listFilter = MutableStateFlow<ListFilter>(ListFilter.All)
    private val categoryFilter = MutableStateFlow<Set<CategoryFilter>>(emptySet())
    private val supermarketFilter = MutableStateFlow<Set<SupermarketFilter>>(emptySet())
    private val filtersVisible = MutableStateFlow(false)

    private val filters = combine(searchQuery, sort, listFilter, categoryFilter, supermarketFilter, ::Filters)

    private val listState = combine(
        getItems(),
        getShoppingLists(),
        getCategories(),
        getSupermarkets(),
        filters
    ) { items, lists, categories, supermarkets, (query, order, requestedFilter, requestedCategories, requestedSupermarkets) ->
        val listNames = lists.associate { it.id to it.name }
        val listsWithItems = lists.filter { list -> items.any { list.id in it.listIds } }
        val hasItemsWithoutList = items.any { it.listIds.isEmpty() }
        // A filter that no longer matches any item falls back to all items.
        val filter = when (requestedFilter) {
            ListFilter.All -> requestedFilter
            ListFilter.NoList -> requestedFilter.takeIf { hasItemsWithoutList }
            is ListFilter.Of -> requestedFilter.takeIf { listsWithItems.any { it.id == requestedFilter.listId } }
        } ?: ListFilter.All

        val categoryNames = categories.associate { it.id to it.name }
        val options = ItemFilterOptions(
            items, categories, supermarkets,
            categoryIdOf = { it.categoryId },
            supermarketIdsOf = { it.supermarketIds }
        )
        val selectedCategories = options.availableCategories(requestedCategories)
        val selectedSupermarkets = options.availableSupermarkets(requestedSupermarkets)

        val byName = compareBy<ItemEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.item.name }
        // Items created at the same time (e.g. all those that existed before items had a date) keep
        // the order of their ids, which grow as items are created.
        val byDate = compareBy<ItemEntry>({ it.item.createdAt }, { it.item.id })
        val comparator = when (order) {
            ItemSort.NAME_ASCENDING -> byName
            ItemSort.NAME_DESCENDING -> byName.reversed()
            ItemSort.OLDEST_FIRST -> byDate
            ItemSort.NEWEST_FIRST -> byDate.reversed()
        }
        val entries = items
            .filter {
                when (filter) {
                    ListFilter.All -> true
                    ListFilter.NoList -> it.listIds.isEmpty()
                    is ListFilter.Of -> filter.listId in it.listIds
                }
            }
            .filter { options.matches(it, selectedCategories, selectedSupermarkets) }
            .filter { it.name.contains(query.trim(), ignoreCase = true) }
            .map { item ->
                ItemEntry(
                    item = item,
                    listNames = item.listIds.mapNotNull(listNames::get).sortedWith(String.CASE_INSENSITIVE_ORDER),
                    categoryName = item.categoryId?.let(categoryNames::get),
                    supermarketNames = supermarkets.filter { it.id in item.supermarketIds }.map { it.name }
                )
            }
            .sortedWith(comparator)
        AllItemsUiState(
            entries = entries,
            categories = categories,
            allLists = lists,
            supermarkets = supermarkets,
            lists = listsWithItems,
            hasItemsWithoutList = hasItemsWithoutList,
            listFilter = filter,
            categoryFilter = selectedCategories,
            filterCategories = options.filterCategories,
            hasUncategorized = options.hasUncategorized,
            categoryCounts = items.groupingBy { options.validCategoryId(it) }.eachCount(),
            supermarketFilter = selectedSupermarkets,
            filterSupermarkets = options.filterSupermarkets,
            hasWithoutSupermarket = options.hasWithoutSupermarket,
            searchQuery = query,
            sort = order,
            totalCount = items.size,
            listCount = listsWithItems.size
        )
    }.onEach { state ->
        // Selected options that no longer have items are forgotten, not just hidden.
        categoryFilter.value = state.categoryFilter
        supermarketFilter.value = state.supermarketFilter
    }

    val uiState: StateFlow<AllItemsUiState> = combine(listState, filtersVisible) { state, visible ->
        state.copy(filtersVisible = visible)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AllItemsUiState())

    /** Shows or hides the filter chips; hiding them keeps the filters applied. */
    fun toggleFiltersVisible() {
        filtersVisible.update { !it }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onListFilterChange(filter: ListFilter) {
        listFilter.value = filter
    }

    /** Selects [option], or deselects it if it was already selected. */
    fun toggleCategoryFilter(option: CategoryFilter) {
        categoryFilter.update { if (option in it) it - option else it + option }
    }

    fun clearCategoryFilter() {
        categoryFilter.value = emptySet()
    }

    /** Selects [option], or deselects it if it was already selected. */
    fun toggleSupermarketFilter(option: SupermarketFilter) {
        supermarketFilter.update { if (option in it) it - option else it + option }
    }

    fun clearSupermarketFilter() {
        supermarketFilter.value = emptySet()
    }

    /** Clears the search and every filter, so every item shows again. */
    fun clearFilters() {
        searchQuery.value = ""
        listFilter.value = ListFilter.All
        categoryFilter.value = emptySet()
        supermarketFilter.value = emptySet()
    }

    fun onSortChange(sort: ItemSort) {
        this.sort.value = sort
    }

    fun create(input: ItemInput) {
        viewModelScope.launch { createItem(input.name, input.unit, input.categoryId, input.listIds, input.supermarketIds) }
    }

    fun update(id: Long, input: ItemInput) {
        viewModelScope.launch { updateItem(id, input.name, input.unit, input.categoryId, input.listIds, input.supermarketIds) }
    }

    /** Adds [item] to the list [listId], as one pending unit, keeping it in its other lists. */
    fun addToList(item: Item, listId: Long) {
        viewModelScope.launch { setItemLists(item, item.listIds + listId) }
    }

    /** Deletes the item everywhere, taking it out of all its lists. */
    fun delete(id: Long) {
        viewModelScope.launch { deleteItem(id) }
    }
}
