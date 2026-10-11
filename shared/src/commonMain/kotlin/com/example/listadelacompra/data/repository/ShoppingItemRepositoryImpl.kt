package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class ShoppingItemRepositoryImpl(
    private val dao: ShoppingItemDao
) : ShoppingItemRepository {

    override fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>> =
        dao.getForList(listId).map { rows -> rows.map { it.toDomain() } }

    override fun getAllShoppingItems(): Flow<List<ShoppingItem>> =
        dao.getAllInLists().map { rows -> rows.map { it.toDomain() } }

    override suspend fun addShoppingItem(listId: Long, itemId: Long?, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) =
        dao.addToList(listId, itemId, name, quantity, unit, categoryId, Clock.System.now().toEpochMilliseconds())

    override suspend fun addItemsToList(listId: Long, quantities: Map<Long, Int>) =
        dao.addItemsToList(listId, quantities)

    override suspend fun updateShoppingItem(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) =
        dao.updateInList(listId, itemId, name, quantity, unit, categoryId)

    override suspend fun setShoppingItemChecked(listId: Long, itemId: Long, isChecked: Boolean) =
        dao.setChecked(listId, itemId, isChecked, Clock.System.now().toEpochMilliseconds())

    override suspend fun setAllShoppingItemsChecked(listId: Long, isChecked: Boolean) =
        dao.setAllChecked(listId, isChecked, Clock.System.now().toEpochMilliseconds())

    override suspend fun removeShoppingItem(listId: Long, itemId: Long) =
        dao.removeFromList(listId, itemId)
}
