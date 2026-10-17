package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.SupermarketDao
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.repository.SupermarketRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Supermarkets and their items over [SupermarketDao]. */
class SupermarketRepositoryImpl(
    private val dao: SupermarketDao
) : SupermarketRepository {

    override fun getSupermarkets(): Flow<List<Supermarket>> =
        combine(dao.getAll(), dao.getSupermarketItems()) { supermarkets, supermarketItems ->
            val itemIdsBySupermarket = supermarketItems.groupBy({ it.supermarketId }, { it.itemId })
            supermarkets.map { it.toDomain(itemIdsBySupermarket[it.id].orEmpty().toSet()) }
        }

    override suspend fun createSupermarket(name: String, itemIds: Set<Long>): Long =
        dao.create(name, itemIds)

    override suspend fun updateSupermarket(id: Long, name: String, itemIds: Set<Long>) =
        dao.update(id, name, itemIds)

    // Only the links to its items go (ON DELETE CASCADE); the items themselves stay.
    override suspend fun deleteSupermarket(id: Long) =
        dao.deleteById(id)
}
