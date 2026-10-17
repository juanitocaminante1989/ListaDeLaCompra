package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.ShoppingItem

/** A time the item was bought; [listName] is null when that list was deleted. */
data class PurchaseRecord(
    val id: Long,
    val purchasedAt: Long,
    val listName: String?
)

/** A list and whether the item is in it; [isCurrent] is the list the detail was opened from. */
data class ListMembership(
    val listId: Long,
    val name: String,
    val inList: Boolean,
    val isCurrent: Boolean
)

/**
 * What the item detail shows: the item as it is in the list, its lists, purchases and when it is
 * due again.
 */
data class ItemDetailUiState(
    /** False until the data is first read, so a missing [item] isn't taken for a removed one. */
    val isLoaded: Boolean = false,
    /** The item as it is in the list; null once it is no longer in it. */
    val item: ShoppingItem? = null,
    val listName: String = "",
    /** Null when the item has no category. */
    val categoryName: String? = null,
    /** Sorted by name; empty when the item is in no supermarket. */
    val supermarketNames: List<String> = emptyList(),
    /** Every time the item was bought, in any list, the most recent first. */
    val purchases: List<PurchaseRecord> = emptyList(),
    /** When it is due again; null until it has been bought often enough to tell. */
    val forecast: ItemForecast? = null,
    /** Purchases in each of the last [PURCHASE_WEEKS] weeks, the oldest first. */
    val weeklyPurchases: List<Int> = emptyList(),
    /** Every list, in their order, with whether the item is in it. */
    val lists: List<ListMembership> = emptyList(),
    /** Offered when editing the item. */
    val categories: List<Category> = emptyList()
) {
    val lastPurchase: PurchaseRecord?
        get() = purchases.firstOrNull()
}
