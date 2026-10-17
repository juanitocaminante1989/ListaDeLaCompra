package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.Supermarket
import kotlinx.coroutines.flow.Flow

/** Supermarkets and the items that can be bought in each. */
interface SupermarketRepository {
    /** Every supermarket with its items, sorted by name. */
    fun getSupermarkets(): Flow<List<Supermarket>>
    suspend fun createSupermarket(name: String, itemIds: Set<Long>): Long
    /** Renames the supermarket and makes it have exactly [itemIds]. */
    suspend fun updateSupermarket(id: Long, name: String, itemIds: Set<Long>)
    /** Deletes the supermarket; its items are kept. */
    suspend fun deleteSupermarket(id: Long)
}
