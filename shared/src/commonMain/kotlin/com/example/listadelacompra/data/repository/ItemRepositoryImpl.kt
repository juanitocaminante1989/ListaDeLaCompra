package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class ItemRepositoryImpl(
    private val dao: ShoppingItemDao
) : ItemRepository {

    override fun getItems(): Flow<List<Item>> =
        combine(dao.getItems(), dao.getListItems(), dao.getSupermarketItems()) { items, listItems, supermarketItems ->
            val listIdsByItem = listItems.groupBy({ it.itemId }, { it.listId })
            val supermarketIdsByItem = supermarketItems.groupBy({ it.itemId }, { it.supermarketId })
            items.map {
                it.toDomain(
                    listIds = listIdsByItem[it.id].orEmpty().toSet(),
                    supermarketIds = supermarketIdsByItem[it.id].orEmpty().toSet()
                )
            }
        }

    override fun getPurchases(itemId: Long): Flow<List<Purchase>> =
        dao.getPurchases(itemId).map { purchases -> purchases.map { it.toDomain() } }

    override suspend fun getAllPurchases(): List<Purchase> =
        dao.getAllPurchases().map { it.toDomain() }

    override suspend fun deletePurchase(id: Long) =
        dao.deletePurchase(id)

    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) =
        dao.createItem(name, unit, categoryId, listIds, supermarketIds, Clock.System.now().toEpochMilliseconds())

    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) =
        dao.updateItemAndLists(id, name, unit, categoryId, listIds, supermarketIds)

    override suspend fun deleteItem(id: Long) =
        dao.deleteItem(id)
}
