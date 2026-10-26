package com.example.listadelacompra.domain.usecase.price

import com.example.listadelacompra.domain.model.SupermarketPrices
import com.example.listadelacompra.domain.nutrition.isSameStore
import com.example.listadelacompra.domain.repository.PriceRepository

/**
 * The Open Prices prices of the product with the barcode [code], with those of the shops of the
 * supermarket called [supermarketName] apart, matched by name ("Dia & go" is "Día"). Throws when
 * they can't be read.
 */
class SearchSupermarketPricesUseCase(
    private val repository: PriceRepository
) {
    suspend operator fun invoke(code: String, supermarketName: String): SupermarketPrices {
        val (inSupermarket, elsewhere) = repository.getPrices(code)
            .sortedByDescending { it.price.date }
            .partition { isSameStore(it.storeName, supermarketName) }
        return SupermarketPrices(inSupermarket, elsewhere)
    }
}
