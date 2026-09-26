package com.example.listadelacompra.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.item.AddShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.DeleteShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.item.GetShoppingItemsUseCase
import com.example.listadelacompra.domain.usecase.item.ToggleShoppingItemCheckedUseCase
import com.example.listadelacompra.domain.usecase.item.UpdateShoppingItemUseCase
import com.example.listadelacompra.domain.usecase.settings.GetItemsViewModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetItemsViewModeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ShoppingListDetailViewModel(
    private val listId: Long,
    getShoppingItems: GetShoppingItemsUseCase,
    getCategories: GetCategoriesUseCase,
    getItemsViewMode: GetItemsViewModeUseCase,
    private val setItemsViewMode: SetItemsViewModeUseCase,
    private val addShoppingItem: AddShoppingItemUseCase,
    private val updateShoppingItem: UpdateShoppingItemUseCase,
    private val toggleShoppingItemChecked: ToggleShoppingItemCheckedUseCase,
    private val deleteShoppingItem: DeleteShoppingItemUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    private val checkedFilter = MutableStateFlow(CheckedFilter.ALL)

    val uiState: StateFlow<ShoppingListDetailUiState> = combine(
        getShoppingItems(listId),
        getCategories(),
        searchQuery,
        combine(sortOrder, checkedFilter, ::Pair),
        getItemsViewMode()
    ) { items, categories, query, (order, filter), mode ->
        val comparator = compareBy<ShoppingItem, String>(
            String.CASE_INSENSITIVE_ORDER
        ) { it.name }
        val visible = items
            .filter { it.name.contains(query.trim(), ignoreCase = true) }
            .filter {
                when (filter) {
                    CheckedFilter.ALL -> true
                    CheckedFilter.PENDING -> !it.isChecked
                    CheckedFilter.CHECKED -> it.isChecked
                }
            }
            .sortedWith(if (order == SortOrder.ASCENDING) comparator else comparator.reversed())

        val categoriesById = categories.associateBy { it.id }
        // Categories come sorted by name from the DAO; items without category go last.
        val groups = if (mode == ViewMode.BY_CATEGORY) {
            val byCategory = visible.groupBy { it.categoryId?.takeIf { id -> id in categoriesById } }
            categories.mapNotNull { category ->
                byCategory[category.id]?.let { CategoryGroup(category, it) }
            } + listOfNotNull(byCategory[null]?.let { CategoryGroup(null, it) })
        } else {
            emptyList()
        }

        ShoppingListDetailUiState(
            items = visible,
            groups = groups,
            categories = categories,
            searchQuery = query,
            sortOrder = order,
            checkedFilter = filter,
            viewMode = mode,
            totalCount = items.size,
            checkedCount = items.count { it.isChecked }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingListDetailUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun toggleSortOrder() {
        sortOrder.update { if (it == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING }
    }

    fun onCheckedFilterChange(filter: CheckedFilter) {
        checkedFilter.value = filter
    }

    // The chosen view mode is persisted (DataStore) and shared by all lists.
    fun toggleViewMode() {
        val next = if (uiState.value.viewMode == ViewMode.FLAT) ViewMode.BY_CATEGORY else ViewMode.FLAT
        viewModelScope.launch { setItemsViewMode(next) }
    }

    fun addItem(name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        viewModelScope.launch { addShoppingItem(listId, name, quantity, unit, categoryId) }
    }

    fun updateItem(id: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        viewModelScope.launch { updateShoppingItem(id, name, quantity, unit, categoryId) }
    }

    fun toggleChecked(id: Long, isChecked: Boolean) {
        viewModelScope.launch { toggleShoppingItemChecked(id, isChecked) }
    }

    fun deleteItem(id: Long) {
        viewModelScope.launch { deleteShoppingItem(id) }
    }
}
