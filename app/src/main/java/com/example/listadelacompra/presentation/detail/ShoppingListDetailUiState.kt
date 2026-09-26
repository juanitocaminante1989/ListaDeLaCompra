package com.example.listadelacompra.presentation.detail

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.presentation.common.SortOrder

/** Items of one category; [category] is null for items without category. */
data class CategoryGroup(
    val category: Category?,
    val items: List<ShoppingItem>
)

data class ShoppingListDetailUiState(
    /** Items already filtered by [searchQuery] and [checkedFilter] and sorted by [sortOrder]. */
    val items: List<ShoppingItem> = emptyList(),
    val groups: List<CategoryGroup> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    val checkedFilter: CheckedFilter = CheckedFilter.ALL,
    val viewMode: ViewMode = ViewMode.FLAT,
    /** Counts over the whole list, ignoring [searchQuery] and [checkedFilter]. */
    val totalCount: Int = 0,
    val checkedCount: Int = 0
)
