package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.ShoppingListDao
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** Shopping lists over [ShoppingListDao]; new lists are stamped with the injected clock. */
class ShoppingListRepositoryImpl(
    private val dao: ShoppingListDao,
    private val clock: Clock
) : ShoppingListRepository {

    override fun getShoppingLists(): Flow<List<ShoppingList>> =
        dao.getAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun createShoppingList(name: String): Long =
        dao.insert(ShoppingListEntity(name = name, createdAt = clock.now().toEpochMilliseconds()))

    override suspend fun renameShoppingList(id: Long, name: String) =
        dao.rename(id, name)

    override suspend fun deleteShoppingList(id: Long) =
        dao.deleteById(id)
}
