package com.example.listadelacompra.presentation.lists

import com.example.listadelacompra.domain.item.boughtItemIds
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.price.ListTotal
import com.example.listadelacompra.domain.price.pendingTotal
import com.example.listadelacompra.presentation.common.NameDateSort

/** How many pending items the summary of a list shows at most. */
const val MAX_PENDING_PREVIEW = 5

/**
 * A list together with how many of its items there are and how many are already bought.
 * [pendingItems] holds every item still to buy; the summary shows the first [MAX_PENDING_PREVIEW].
 * [isPinned] says whether the user pinned it to be always featured. [pendingCost] is what the
 * pending items are reckoned to cost.
 */
data class ShoppingListEntry(
    val shoppingList: ShoppingList,
    val itemCount: Int,
    val checkedCount: Int,
    val pendingItems: List<ShoppingItem> = emptyList(),
    val isPinned: Boolean = false,
    val pendingCost: ListTotal = ListTotal(0.0, 0, 0)
) {
    val pendingCount: Int get() = itemCount - checkedCount

    /** Whether every item is bought; an empty list isn't complete. */
    val isComplete: Boolean get() = itemCount > 0 && pendingCount == 0
    val pendingPreview: List<ShoppingItem> get() = pendingItems.take(MAX_PENDING_PREVIEW)

    /** The summary opens the sheet of pending items only when it can't show them all, i.e. more than [MAX_PENDING_PREVIEW]. */
    val canOpenPendingSheet: Boolean get() = pendingCount > MAX_PENDING_PREVIEW
}

/**
 * Each of [lists] with its items among [items] (every item of every list), [pinnedListId] marked
 * as pinned. Items are shared by the lists, so one bought in any list counts as bought in every
 * list it is in. [catalog] (every item) gives the prices that [ShoppingListEntry.pendingCost] adds up.
 */
fun shoppingListEntries(
    lists: List<ShoppingList>,
    items: List<ShoppingItem>,
    pinnedListId: Long? = null,
    catalog: List<Item> = emptyList()
): List<ShoppingListEntry> {
    val itemsByList = items.groupBy { it.listId }
    val bought = items.boughtItemIds()
    return lists.map { list ->
        val listItems = itemsByList[list.id].orEmpty()
        val pending = listItems.filterNot { it.id in bought }
        ShoppingListEntry(
            shoppingList = list,
            itemCount = listItems.size,
            checkedCount = listItems.size - pending.size,
            pendingItems = pending,
            isPinned = list.id == pinnedListId,
            pendingCost = pendingTotal(pending, catalog)
        )
    }
}

/** What the lists tab shows. */
data class ShoppingListsUiState(
    /** Every list, already ordered by [sort]. */
    val shoppingLists: List<ShoppingListEntry> = emptyList(),
    val sort: NameDateSort = NameDateSort.NEWEST_FIRST
) {
    /** Different items still to buy across every list; one in several lists counts once. */
    val pendingTotal: Int get() = shoppingLists.flatMap { it.pendingItems }.distinctBy { it.id }.size

    /** How many lists have something still to buy. */
    val listsWithPending: Int get() = shoppingLists.count { it.pendingCount > 0 }

    /**
     * The list shown first and large: the pinned one, even with nothing to buy; otherwise the
     * first one with something still to buy, if any.
     */
    val featured: ShoppingListEntry?
        get() = shoppingLists.firstOrNull { it.isPinned } ?: shoppingLists.firstOrNull { it.pendingCount > 0 }

    /** Every list but [featured], in their order. */
    val others: List<ShoppingListEntry> get() = shoppingLists.filter { it != featured }

    /** Lists of [others] with everything bought; they go apart, after the rest, each group in [sort] order. */
    val completed: List<ShoppingListEntry> get() = others.filter { it.isComplete }

    /** Lists of [others] still to buy, or empty. */
    val inProgress: List<ShoppingListEntry> get() = others.filterNot { it.isComplete }
}
