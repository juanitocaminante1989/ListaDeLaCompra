package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.domain.model.Purchase

fun PurchaseEntity.toDomain(): Purchase = Purchase(
    id = id,
    itemId = itemId,
    listId = listId,
    purchasedAt = purchasedAt
)
