package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.NutritionProduct

/**
 * Products and their nutrition values from Open Food Facts, over the network. Every call throws
 * when there is no connection or the service fails.
 */
interface NutritionRepository {
    /** Products matching [query], the best matches first. */
    suspend fun searchProducts(query: String): List<NutritionProduct>

    /** The product with the barcode [code], with its current values; null if there is none. */
    suspend fun getProduct(code: String): NutritionProduct?
}
