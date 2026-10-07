package com.example.listadelacompra.domain.model

/**
 * An [Item] as it appears in one list. [id] is the item id; [quantity] and [isChecked]
 * belong to this list only, the rest is shared by every list the item is in.
 * [createdAt] is when the item was created, in epoch milliseconds.
 */
data class ShoppingItem(
    val id: Long = 0,
    val listId: Long,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit = ItemUnit.UNITS,
    val isChecked: Boolean = false,
    val categoryId: Long? = null,
    val createdAt: Long = 0
)
