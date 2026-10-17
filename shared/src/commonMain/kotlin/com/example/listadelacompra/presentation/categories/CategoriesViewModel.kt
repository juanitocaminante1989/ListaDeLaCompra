package com.example.listadelacompra.presentation.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.usecase.category.CreateCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.DeleteCategoryUseCase
import com.example.listadelacompra.domain.usecase.category.GetCategoriesUseCase
import com.example.listadelacompra.domain.usecase.category.RenameCategoryUseCase
import com.example.listadelacompra.domain.usecase.item.GetItemsUseCase
import com.example.listadelacompra.presentation.common.SortOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A category together with how many items use it and their names, sorted. */
data class CategoryEntry(
    val category: Category,
    val itemCount: Int,
    val itemNames: List<String> = emptyList()
)

/** Which categories the categories screen shows, by whether some item uses them. */
enum class CategoryUsageFilter { ALL, WITH_ITEMS, EMPTY }

/** What the categories screen shows. */
data class CategoriesUiState(
    /** Entries already filtered by [searchQuery] and [usageFilter], and sorted by [sortOrder]. */
    val entries: List<CategoryEntry> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    val usageFilter: CategoryUsageFilter = CategoryUsageFilter.ALL,
    /** Whether the filter chips are shown; they start hidden, as in the other screens. */
    val filtersVisible: Boolean = false,
    /** Counts over every category, ignoring the search and the filter. */
    val totalCount: Int = 0,
    val withItemsCount: Int = 0,
    /** Items of the fullest category, so each one can be shown in proportion to it. */
    val maxItemCount: Int = 0
) {
    /** Whether the search or the filter may be hiding categories. */
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || usageFilter != CategoryUsageFilter.ALL
}

/** What the user typed and chose to find categories, combined with the data to build the state. */
private data class Filters(
    val query: String,
    val order: SortOrder,
    val usage: CategoryUsageFilter,
    val visible: Boolean
)

/**
 * State and actions of the categories screen: lists the categories with the items that use them,
 * filtered, searched and sorted.
 */
class CategoriesViewModel(
    getCategories: GetCategoriesUseCase,
    getItems: GetItemsUseCase,
    private val createCategory: CreateCategoryUseCase,
    private val renameCategory: RenameCategoryUseCase,
    private val deleteCategory: DeleteCategoryUseCase
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.ASCENDING)
    private val usageFilter = MutableStateFlow(CategoryUsageFilter.ALL)
    private val filtersVisible = MutableStateFlow(false)

    private val filters = combine(searchQuery, sortOrder, usageFilter, filtersVisible, ::Filters)

    val uiState: StateFlow<CategoriesUiState> = combine(
        getCategories(),
        getItems(),
        filters
    ) { categories, items, (query, order, usage, visible) ->
        val namesByCategory = items.groupBy({ it.categoryId }, { it.name })
        val all = categories.map { category ->
            val names = namesByCategory[category.id].orEmpty().sortedWith(String.CASE_INSENSITIVE_ORDER)
            CategoryEntry(category, names.size, names)
        }
        val comparator = compareBy<CategoryEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.category.name }
        val entries = all
            .filter { it.category.name.contains(query.trim(), ignoreCase = true) }
            .filter {
                when (usage) {
                    CategoryUsageFilter.ALL -> true
                    CategoryUsageFilter.WITH_ITEMS -> it.itemCount > 0
                    CategoryUsageFilter.EMPTY -> it.itemCount == 0
                }
            }
            .sortedWith(if (order == SortOrder.ASCENDING) comparator else comparator.reversed())
        CategoriesUiState(
            entries = entries,
            searchQuery = query,
            sortOrder = order,
            usageFilter = usage,
            filtersVisible = visible,
            totalCount = all.size,
            withItemsCount = all.count { it.itemCount > 0 },
            maxItemCount = all.maxOfOrNull { it.itemCount } ?: 0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun toggleSortOrder() {
        sortOrder.update { if (it == SortOrder.ASCENDING) SortOrder.DESCENDING else SortOrder.ASCENDING }
    }

    fun onUsageFilterChange(filter: CategoryUsageFilter) {
        usageFilter.value = filter
    }

    /** Shows or hides the filter chips; hiding them keeps the filter applied. */
    fun toggleFiltersVisible() {
        filtersVisible.update { !it }
    }

    /** Clears the search and the filter, so every category shows again. */
    fun clearFilters() {
        searchQuery.value = ""
        usageFilter.value = CategoryUsageFilter.ALL
    }

    fun create(name: String) {
        viewModelScope.launch { createCategory(name) }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { renameCategory(id, name) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deleteCategory(id) }
    }
}
