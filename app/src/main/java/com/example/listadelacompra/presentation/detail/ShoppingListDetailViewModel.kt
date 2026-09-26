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
    private val categoryFilter = MutableStateFlow<Set<CategoryFilter>>(emptySet())

    val uiState: StateFlow<ShoppingListDetailUiState> = combine(
        getShoppingItems(listId),
        getCategories(),
        searchQuery,
        combine(sortOrder, checkedFilter, categoryFilter, ::Triple),
        getItemsViewMode()
    ) { items, categories, query, (order, filter, requestedCategories), mode ->
        val comparator = compareBy<ShoppingItem, String>(
            String.CASE_INSENSITIVE_ORDER
        ) { it.name }
        val categoriesById = categories.associateBy { it.id }
        // Items pointing to a deleted category count as uncategorized.
        fun ShoppingItem.validCategoryId() = categoryId?.takeIf { it in categoriesById }
        fun ShoppingItem.categoryOption() =
            validCategoryId()?.let { CategoryFilter.Of(it) } ?: CategoryFilter.Uncategorized

        val usedCategoryIds = items.mapNotNullTo(HashSet()) { it.validCategoryId() }
        val filterCategories = categories.filter { it.id in usedCategoryIds }
        val hasUncategorized = items.any { it.validCategoryId() == null }
        // Drop selected options that no longer have items (last one deleted, category removed),
        // so they don't silently come back when an item of that category is added again.
        val selectedCategories = requestedCategories.filterTo(HashSet()) {
            when (it) {
                is CategoryFilter.Of -> it.categoryId in usedCategoryIds
                CategoryFilter.Uncategorized -> hasUncategorized
            }
        }
        if (selectedCategories != requestedCategories) categoryFilter.value = selectedCategories

        // The search matches the item name or the name of its category.
        val q = query.trim()
        val visible = items
            .filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.validCategoryId()?.let { id -> categoriesById.getValue(id).name.contains(q, ignoreCase = true) } == true
            }
            .filter {
                when (filter) {
                    CheckedFilter.ALL -> true
                    CheckedFilter.PENDING -> !it.isChecked
                    CheckedFilter.CHECKED -> it.isChecked
                }
            }
            .filter { selectedCategories.isEmpty() || it.categoryOption() in selectedCategories }
            .sortedWith(if (order == SortOrder.ASCENDING) comparator else comparator.reversed())

        // Categories come sorted by name from the DAO; items without category go last.
        val groups = if (mode == ViewMode.BY_CATEGORY) {
            val byCategory = visible.groupBy { it.validCategoryId() }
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
            categoryFilter = selectedCategories,
            filterCategories = filterCategories,
            hasUncategorized = hasUncategorized,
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

    /** Selects [option], or deselects it if it was already selected. */
    fun toggleCategoryFilter(option: CategoryFilter) {
        categoryFilter.update { if (option in it) it - option else it + option }
    }

    fun clearCategoryFilter() {
        categoryFilter.value = emptySet()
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
