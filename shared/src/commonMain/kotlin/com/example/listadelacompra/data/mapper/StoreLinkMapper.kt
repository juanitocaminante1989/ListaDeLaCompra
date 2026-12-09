package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import com.example.listadelacompra.domain.model.StoreLink

/** The EasyCompra product this row is linked to; null when it isn't linked. */
fun SupermarketItemEntity.toStoreLink(): StoreLink? {
    val columns = store ?: return null
    val chain = columns.storeChain ?: return null
    val productId = columns.storeProductId ?: return null
    return StoreLink(
        chain = chain,
        productId = productId,
        productName = columns.storeProductName ?: productId,
        priceFromStore = priceFromStore,
        nutritionFromStore = nutritionFromStore
    )
}
