package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreProduct

/**
 * The catalogs of Spanish supermarket chains on EasyCompra, over the network: one file per chain,
 * copied once a day from each chain's shop. Every call throws when there is no connection or the
 * files can't be read.
 */
interface StoreCatalogRepository {
    /** The chains that have a catalog. */
    suspend fun chains(): List<StoreChain>

    /** Every product of the chain [chain] (a [StoreChain.key]), as of the last copy. */
    suspend fun products(chain: String): List<StoreProduct>
}
