package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ShoppingItemRow
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ShoppingItem

fun ShoppingItemRow.toDomain(): ShoppingItem = ShoppingItem(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    isChecked = isChecked,
    categoryId = categoryId,
    createdAt = createdAt
)

fun ItemEntity.toDomain(listIds: Set<Long>, supermarketIds: Set<Long> = emptySet()): Item = Item(
    id = id,
    name = name,
    unit = unit,
    categoryId = categoryId,
    listIds = listIds,
    supermarketIds = supermarketIds,
    createdAt = createdAt
)
