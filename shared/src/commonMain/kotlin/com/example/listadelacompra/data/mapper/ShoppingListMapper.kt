package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.domain.model.ShoppingList

/** The shopping list this row stands for. */
fun ShoppingListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    name = name,
    createdAt = createdAt
)

/** The row that stores this shopping list. */
fun ShoppingList.toEntity(): ShoppingListEntity = ShoppingListEntity(
    id = id,
    name = name,
    createdAt = createdAt
)
