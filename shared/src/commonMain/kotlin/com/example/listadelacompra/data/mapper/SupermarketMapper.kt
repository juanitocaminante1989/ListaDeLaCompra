package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.domain.model.Supermarket

fun SupermarketEntity.toDomain(itemIds: Set<Long>): Supermarket = Supermarket(
    id = id,
    name = name,
    itemIds = itemIds
)
