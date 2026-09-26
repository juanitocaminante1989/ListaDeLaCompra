package com.example.listadelacompra.presentation.items

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetAllShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.list.GetShoppingListsUseCase
import com.example.listadelacompra.presentation.common.SortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An item together with the names of the list and category it belongs to. */
data class ItemEntry(
    val item: ShoppingItem,
    val listName: String,
    val categoryName: String?
)

data class AllItemsUiState(
    /** Entries already filtered by [listFilter] and [searchQuery], and sorted by [sortOrder]. */
    val entries: List<ItemEntry> = emptyList(),
    val categories: List<Category> = emptyList(),
    /** Lists that have at least one item, offered as filters. */
    val lists: List<ShoppingList> = emptyList(),
    /** Id of the list to show, or null for all lists. */
    val listFilter: Long? = null,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    /** Counts over every item, ignoring filters. */
    val totalCount: Int = 0,
    val listCount: Int = 0
)

private data class Filters(val query: String, val order: SortOrder, val listId: Long?)

class AllItemsViewModel(
    getAllShoppingItems: GetAllShoppingItemsUseCase,
    getShoppingLists: GetShoppingListsUseCase,
    getCategories: GetCategoriesUseCase,
    private val updateShoppingItem: UpdateShoppingItemUseCase,
    private val deleteShoppingItem: DeleteShoppingItemUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    private val listFilter = MutableStateFlow<Long?>(null)

    private val filters = combine(searchQuery, sortOrder, listFilter, ::Filters)

    val uiState: StateFlow<AllItemsUiState> = combine(
        getAllShoppingItems(),
        getShoppingLists(),
        getCategories(),
        filters
    ) { items, lists, categories, (query, order, requestedListId) ->
        val listNames = lists.associate { it.id to it.name }
        val listsWithItems = lists.filter { list -> items.any { it.listId == list.id } }
        // A filter pointing at a list that no longer has items falls back to all lists.
        val listId = requestedListId?.takeIf { id -> listsWithItems.any { it.id == id } }
        val categoryNames = categories.associate { it.id to it.name }
        val comparator = compareBy<ItemEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.item.name }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.listName }
        val entries = items
            .filter { listId == null || it.listId == listId }
            .filter { it.name.contains(query.trim(), ignoreCase = true) }
            .map { ItemEntry(it, listNames[it.listId].orEmpty(), it.categoryId?.let(categoryNames::get)) }
            .sortedWith(if (order == SortOrder.ASCENDING) comparator else comparator.reversed())
        AllItemsUiState(
            entries = entries,
            categories = categories,
            lists = listsWithItems,
            listFilter = listId,
            searchQuery = query,
            sortOrder = order,
            totalCount = items.size,
            listCount = listsWithItems.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AllItemsUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onListFilterChange(listId: Long?) {
        listFilter.value = listId
    }

    fun toggleSortOrder() {
        sortOrder.update { if (it == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING }
    }

    fun updateItem(id: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        viewModelScope.launch { updateShoppingItem(id, name, quantity, unit, categoryId) }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch { deleteShoppingItem(id) }
    }
}
