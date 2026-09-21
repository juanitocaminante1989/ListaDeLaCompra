package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ShoppingItemEntity
import com.example.listadelacompra.domain.model.ShoppingItem

fun ShoppingItemEntity.toDomain(): ShoppingItem = ShoppingItem(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    isChecked = isChecked
)

fun ShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    isChecked = isChecked
)
