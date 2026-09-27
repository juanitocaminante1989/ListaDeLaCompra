package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ItemRepositoryImpl(
    private val dao: ShoppingItemDao
) : ItemRepository {

    override fun getItems(): Flow<List<Item>> =
        combine(dao.getItems(), dao.getListItems()) { items, listItems ->
            val listIdsByItem = listItems.groupBy({ it.itemId }, { it.listId })
            items.map { it.toDomain(listIdsByItem[it.id].orEmpty().toSet()) }
        }

    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>) =
        dao.createItem(name, unit, categoryId, listIds)

    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>) =
        dao.updateItemAndLists(id, name, unit, categoryId, listIds)

    override suspend fun deleteItem(id: Long) =
        dao.deleteItem(id)
}
