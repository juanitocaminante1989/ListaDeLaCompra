package com.example.listadelacompra.domain.usecase.fakes

import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.repository.StoreCatalogRepository

/**
 * EasyCompra catalogs held in memory: the [products] of each chain key, changed by hand between
 * calls. While [failing], every call throws, as without connection; [reads] counts catalog reads.
 */
class FakeStoreCatalog(
    var products: Map<String, List<StoreProduct>> = emptyMap(),
    var failing: Boolean = false
) : StoreCatalogRepository {
    var reads = 0
        private set

    override suspend fun chains(): List<StoreChain> {
        if (failing) error("No connection")
        return products.keys.sorted().map { StoreChain(it, it.replaceFirstChar { it.uppercase() }) }
    }

    override suspend fun products(chain: String): List<StoreProduct> {
        if (failing) error("No connection")
        reads++
        return products[chain].orEmpty()
    }
}
