package com.example.listadelacompra.domain.usecase.store

import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.repository.StoreCatalogRepository
import com.example.listadelacompra.domain.store.chainOf as chainNamed
import com.example.listadelacompra.domain.store.searchStoreProducts

/**
 * Searches the EasyCompra catalog of the chain the supermarket called [supermarketName] is, to link
 * an item to one of its products: those called like the query, with the one of the item's
 * [barcode] first. Throws when the catalog can't be read.
 */
class SearchStoreProductsUseCase(
    private val catalog: StoreCatalogRepository
) {
    /** The chain of the supermarket called [supermarketName]; null when EasyCompra has none like it. */
    suspend fun chainOf(supermarketName: String): StoreChain? =
        chainNamed(supermarketName, catalog.chains())

    suspend operator fun invoke(chain: StoreChain, query: String, barcode: String?): List<StoreProduct> =
        searchStoreProducts(catalog.products(chain.key), query.trim(), barcode)
}
