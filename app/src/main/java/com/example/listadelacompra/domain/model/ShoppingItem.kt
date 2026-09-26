package com.example.listadelacompra.domain.model

data class ShoppingItem(
    val id: Long = 0,
    val listId: Long,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit = ItemUnit.UNITS,
    val isChecked: Boolean = false,
    val categoryId: Long? = null
)
