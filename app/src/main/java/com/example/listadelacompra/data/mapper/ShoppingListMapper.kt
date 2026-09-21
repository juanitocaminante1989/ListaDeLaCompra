package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.domain.model.ShoppingList

fun ShoppingListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    name = name,
    createdAt = createdAt
)

fun ShoppingList.toEntity(): ShoppingListEntity = ShoppingListEntity(
    id = id,
    name = name,
    createdAt = createdAt
)
