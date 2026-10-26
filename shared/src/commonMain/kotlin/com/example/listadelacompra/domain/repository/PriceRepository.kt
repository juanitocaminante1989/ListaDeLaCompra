package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice

/**
 * Prices that people share on Open Prices, over the network. Every call throws when there is no
 * connection or the service fails.
 */
interface PriceRepository {
    /** The latest prices in euros of the product with the barcode [code], in any shop, the most recent first. */
    suspend fun getPrices(code: String): List<StorePrice>

    /** Products whose name contains [query] and have some price, in any country, those with most prices first. */
    suspend fun searchProducts(query: String): List<PriceProduct>
}
