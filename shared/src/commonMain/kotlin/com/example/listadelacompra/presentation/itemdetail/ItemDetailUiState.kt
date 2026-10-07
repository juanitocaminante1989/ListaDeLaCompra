package com.example.listadelacompra.presentation.itemdetail

import com.example.listadelacompra.domain.model.ShoppingItem

/** A time the item was bought; [listName] is null when that list was deleted. */
data class PurchaseRecord(
    val id: Long,
    val purchasedAt: Long,
    val listName: String?
)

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
    val purchases: List<PurchaseRecord> = emptyList()
) {
    val lastPurchase: PurchaseRecord?
        get() = purchases.firstOrNull()
}
