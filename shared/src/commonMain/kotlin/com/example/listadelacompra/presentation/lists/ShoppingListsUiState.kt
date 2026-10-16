package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList

/** How many pending items the summary of a list shows at most. */
const val MAX_PENDING_PREVIEW = 5

/**
 * A list together with how many of its items there are and how many are already bought.
 * [pendingItems] holds every item still to buy; the summary shows the first [MAX_PENDING_PREVIEW].
 */
data class ShoppingListEntry(
    val shoppingList: ShoppingList,
    val itemCount: Int,
    val checkedCount: Int,
    val pendingItems: List<ShoppingItem> = emptyList()
) {
    val pendingCount: Int get() = itemCount - checkedCount
    val pendingPreview: List<ShoppingItem> get() = pendingItems.take(MAX_PENDING_PREVIEW)

    /** The summary opens the sheet of pending items only when it can't show them all, i.e. more than [MAX_PENDING_PREVIEW]. */
    val canOpenPendingSheet: Boolean get() = pendingCount > MAX_PENDING_PREVIEW
}

data class ShoppingListsUiState(
    val shoppingLists: List<ShoppingListEntry> = emptyList()
) {
    /** Items still to buy across every list. */
    val pendingTotal: Int get() = shoppingLists.sumOf { it.pendingCount }

    /** How many lists have something still to buy. */
    val listsWithPending: Int get() = shoppingLists.count { it.pendingCount > 0 }

    /** The list shown first and large: the first one with something still to buy, if any. */
    val featured: ShoppingListEntry? get() = shoppingLists.firstOrNull { it.pendingCount > 0 }

    /** Every list but [featured], in their order. */
    val others: List<ShoppingListEntry> get() = shoppingLists.filter { it != featured }
}
