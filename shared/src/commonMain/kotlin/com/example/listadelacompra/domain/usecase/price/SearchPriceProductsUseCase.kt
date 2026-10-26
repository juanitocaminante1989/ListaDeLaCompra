package com.example.listadelacompra.domain.usecase.price

import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.repository.PriceRepository

/**
 * Searches Open Prices for products called like [query], to look up the prices of an item that
 * isn't linked to any product. The product picked is only used for that, never kept. Throws when
 * the search can't be done.
 */
class SearchPriceProductsUseCase(
    private val repository: PriceRepository
) {
    suspend operator fun invoke(query: String): List<PriceProduct> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return repository.searchProducts(trimmed)
    }
}
