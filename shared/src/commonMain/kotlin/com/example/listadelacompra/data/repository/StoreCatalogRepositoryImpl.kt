package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.mapper.toStoreProduct
import com.example.listadelacompra.data.remote.EasyCompraApi
import com.example.listadelacompra.data.remote.EcIndex
import com.example.listadelacompra.domain.model.StoreChain
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.repository.StoreCatalogRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * EasyCompra catalogs over [EasyCompraApi], kept in memory while the app runs: the catalogs are
 * copied once a day and weigh up to a few MB, so the index is read again at most once an hour and
 * a chain's catalog only when the index says it was copied again.
 */
class StoreCatalogRepositoryImpl(
    private val api: EasyCompraApi,
    private val clock: Clock
) : StoreCatalogRepository {

    private val mutex = Mutex()
    private var index: EcIndex? = null
    private var indexReadAt: Instant? = null
    private val catalogs = mutableMapOf<String, CachedCatalog>()

    override suspend fun chains(): List<StoreChain> =
        currentIndex().supermarkets.keys.sorted().map { StoreChain(it, it.chainName()) }

    override suspend fun products(chain: String): List<StoreProduct> {
        val index = currentIndex()
        val file = index.supermarkets[chain]?.file ?: return emptyList()
        val updatedAt = index.updatedAt.orEmpty()
        mutex.withLock { catalogs[chain]?.takeIf { it.updatedAt == updatedAt }?.let { return it.products } }
        val date = index.copyDate()
        val products = api.products(file).mapNotNull { it.toStoreProduct(chain, date) }
        mutex.withLock { catalogs[chain] = CachedCatalog(updatedAt, products) }
        return products
    }

    private suspend fun currentIndex(): EcIndex {
        val now = clock.now()
        mutex.withLock {
            val readAt = indexReadAt
            val cached = index
            if (cached != null && readAt != null && now - readAt < INDEX_MAX_AGE) return cached
        }
        val fresh = api.index()
        mutex.withLock {
            index = fresh
            indexReadAt = now
        }
        return fresh
    }

    /** The day the catalogs were copied, in the phone's time zone; today when the index doesn't say. */
    private fun EcIndex.copyDate(): LocalDate =
        updatedAt?.let { runCatching { Instant.parse(it).toLocalDateTime(TimeZone.currentSystemDefault()).date }.getOrNull() }
            ?: clock.today()

    private class CachedCatalog(val updatedAt: String, val products: List<StoreProduct>)

    private companion object {
        val INDEX_MAX_AGE = 1.hours
    }
}

/** The name a chain is shown with, from its key: "mercadona" is "Mercadona". */
private fun String.chainName(): String = replaceFirstChar { it.uppercase() }
