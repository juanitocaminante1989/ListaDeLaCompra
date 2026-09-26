package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ShoppingItemEntity
import com.example.listadelacompra.domain.model.ShoppingItem

fun ShoppingItemEntity.toDomain(): ShoppingItem = ShoppingItem(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    isChecked = isChecked,
    categoryId = categoryId
)

fun ShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    isChecked = isChecked,
    categoryId = categoryId
)
