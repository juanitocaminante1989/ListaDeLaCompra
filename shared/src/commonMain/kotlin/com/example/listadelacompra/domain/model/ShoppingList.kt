package com.example.listadelacompra.domain.model

/** A shopping list; [createdAt] is in epoch milliseconds. */
data class ShoppingList(
    val id: Long = 0,
    val name: String,
    val createdAt: Long
)
