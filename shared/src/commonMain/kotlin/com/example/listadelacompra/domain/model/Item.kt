package com.example.listadelacompra.domain.model

/**
 * An item on its own. It can be in no list or in several; [listIds] are the lists it is in and
 * [supermarketIds] the supermarkets where it can be bought. [createdAt] is in epoch milliseconds.
 */
data class Item(
    val id: Long = 0,
    val name: String,
    val unit: ItemUnit = ItemUnit.UNITS,
    val categoryId: Long? = null,
    val listIds: Set<Long> = emptySet(),
    val supermarketIds: Set<Long> = emptySet(),
    val createdAt: Long = 0
)
