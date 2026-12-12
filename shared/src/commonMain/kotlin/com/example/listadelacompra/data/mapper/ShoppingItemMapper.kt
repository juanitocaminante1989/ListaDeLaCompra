package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ShoppingItemRow
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.StoreLink

/** The item as it is in its list, from a query row. */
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

/**
 * The item this row stands for, with the lists and supermarkets it is in, and its Open Food Facts
 * product, price and EasyCompra link in each of those supermarkets.
 */
fun ItemEntity.toDomain(
    listIds: Set<Long>,
    supermarketIds: Set<Long> = emptySet(),
    supermarketNutrition: Map<Long, NutritionProduct> = emptyMap(),
    supermarketPrices: Map<Long, ItemPrice> = emptyMap(),
    supermarketStoreLinks: Map<Long, StoreLink> = emptyMap()
): Item = Item(
    id = id,
    name = name,
    unit = unit,
    categoryId = categoryId,
    listIds = listIds,
    supermarketIds = supermarketIds,
    createdAt = createdAt,
    nutrition = nutrition?.toDomain(),
    supermarketNutrition = supermarketNutrition,
    supermarketPrices = supermarketPrices,
    supermarketStoreLinks = supermarketStoreLinks
)
