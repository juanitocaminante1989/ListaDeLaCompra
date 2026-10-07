package com.example.listadelacompra.data.local.entity

import com.example.listadelacompra.domain.model.ItemUnit

/** An item as it appears in one list: [ItemEntity] joined with its [ListItemEntity]. */
data class ShoppingItemRow(
    val id: Long,
    val listId: Long,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit,
    val isChecked: Boolean,
    val categoryId: Long?,
    val createdAt: Long
)
