package com.example.listadelacompra.domain.usecase.nutrition

import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.repository.NutritionRepository

/**
 * Searches Open Food Facts for [query]. Products without any nutrition value are left out, since
 * there is nothing to take from them. Throws when the search can't be done.
 */
class SearchNutritionProductsUseCase(
    private val repository: NutritionRepository
) {
    suspend operator fun invoke(query: String): List<NutritionProduct> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return repository.searchProducts(trimmed).filterNot { it.nutrition.isEmpty }
    }
}
