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
import com.example.listadelacompra.domain.usecase.item.UpdateItemUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.domain.usecase.supermarket.GetSupermarketsUseCase
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.presentation.detail.components.ItemInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

data class AllItemsUiState(
    /** Entries already filtered by [listFilter] and [searchQuery], and sorted by [sortOrder]. */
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
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    /** Counts over every item, ignoring filters. */
    val totalCount: Int = 0,
    val listCount: Int = 0
)

private data class Filters(val query: String, val order: SortOrder, val list: ListFilter)

class AllItemsViewModel(
    getItems: GetItemsUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getCategories: GetCategoriesUseCase,
    getSupermarkets: GetSupermarketsUseCase,
    private val createItem: CreateItemUseCase,
    private val updateItem: UpdateItemUseCase,
    private val deleteItem: DeleteItemUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    private val listFilter = MutableStateFlow<ListFilter>(ListFilter.All)

    private val filters = combine(searchQuery, sortOrder, listFilter, ::Filters)

    val uiState: StateFlow<AllItemsUiState> = combine(
        getItems(),
        getShoppingLists(),
        getCategories(),
        getSupermarkets(),
        filters
    ) { items, lists, categories, supermarkets, (query, order, requestedFilter) ->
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
        val comparator = compareBy<ItemEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.item.name }
        val entries = items
            .filter {
                when (filter) {
                    ListFilter.All -> true
                    ListFilter.NoList -> it.listIds.isEmpty()
                    is ListFilter.Of -> filter.listId in it.listIds
                }
            }
            .filter { it.name.contains(query.trim(), ignoreCase = true) }
            .map { item ->
                ItemEntry(
                    item = item,
                    listNames = item.listIds.mapNotNull(listNames::get).sortedWith(String.CASE_INSENSITIVE_ORDER),
                    categoryName = item.categoryId?.let(categoryNames::get),
                    supermarketNames = supermarkets.filter { it.id in item.supermarketIds }.map { it.name }
                )
            }
            .sortedWith(if (order == SortOrder.ASCENDING) comparator else comparator.reversed())
        AllItemsUiState(
            entries = entries,
            categories = categories,
            allLists = lists,
            supermarkets = supermarkets,
            lists = listsWithItems,
            hasItemsWithoutList = hasItemsWithoutList,
            listFilter = filter,
            searchQuery = query,
            sortOrder = order,
            totalCount = items.size,
            listCount = listsWithItems.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AllItemsUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onListFilterChange(filter: ListFilter) {
        listFilter.value = filter
    }

    fun toggleSortOrder() {
        sortOrder.update { if (it == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING }
    }

    fun create(input: ItemInput) {
        viewModelScope.launch { createItem(input.name, input.unit, input.categoryId, input.listIds, input.supermarketIds) }
    }

    fun update(id: Long, input: ItemInput) {
        viewModelScope.launch { updateItem(id, input.name, input.unit, input.categoryId, input.listIds, input.supermarketIds) }
    }

    /** Deletes the item everywhere, taking it out of all its lists. */
    fun delete(id: Long) {
        viewModelScope.launch { deleteItem(id) }
    }
}
