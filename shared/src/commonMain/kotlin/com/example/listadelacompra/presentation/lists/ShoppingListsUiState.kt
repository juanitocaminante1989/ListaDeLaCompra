package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList

/** How many pending items the summary of a list shows at most. */
const val MAX_PENDING_PREVIEW = 5

/**
 * A list together with how many of its items there are and how many are already bought.
 * [pendingPreview] holds the first [MAX_PENDING_PREVIEW] items still to buy.
 */
data class ShoppingListEntry(
    val shoppingList: ShoppingList,
    val itemCount: Int,
    val checkedCount: Int,
    val pendingPreview: List<ShoppingItem> = emptyList()
) {
    val pendingCount: Int get() = itemCount - checkedCount
}

data class ShoppingListsUiState(
    val shoppingLists: List<ShoppingListEntry> = emptyList()
)
