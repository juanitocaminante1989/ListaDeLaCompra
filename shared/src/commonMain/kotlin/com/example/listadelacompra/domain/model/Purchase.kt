package com.example.listadelacompra.domain.model

/** A time [itemId] was bought, in [listId] (null if that list was deleted), at [purchasedAt] epoch millis. */
data class Purchase(
    val id: Long = 0,
    val itemId: Long,
    val listId: Long?,
    val purchasedAt: Long
)
