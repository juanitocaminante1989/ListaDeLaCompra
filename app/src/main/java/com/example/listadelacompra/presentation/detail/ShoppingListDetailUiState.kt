package com.example.listadelacompra.presentation.detail

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ShoppingItem

enum class SortOrder { ASCENDING, DESCENDING }

enum class ViewMode { FLAT, BY_CATEGORY }

/** Items of one category; [category] is null for items without category. */
data class CategoryGroup(
    val category: Category?,
    val items: List<ShoppingItem>
)

data class ShoppingListDetailUiState(
    /** Items already filtered by [searchQuery] and sorted by [sortOrder]. */
    val items: List<ShoppingItem> = emptyList(),
    val groups: List<CategoryGroup> = emptyList(),
    val categories: List<Category> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    val viewMode: ViewMode = ViewMode.FLAT
)
