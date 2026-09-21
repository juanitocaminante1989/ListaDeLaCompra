package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.local.entity.ShoppingItemEntity
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ShoppingItemRepositoryImpl(
    private val dao: ShoppingItemDao
) : ShoppingItemRepository {

    override fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>> =
        dao.getForList(listId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun addShoppingItem(listId: Long, name: String, quantity: Int, unit: ItemUnit) {
        dao.insert(ShoppingItemEntity(listId = listId, name = name, quantity = quantity, unit = unit))
    }

    override suspend fun updateShoppingItem(id: Long, name: String, quantity: Int, unit: ItemUnit) =
        dao.update(id, name, quantity, unit)

    override suspend fun setShoppingItemChecked(id: Long, isChecked: Boolean) =
        dao.setChecked(id, isChecked)

    override suspend fun deleteShoppingItem(id: Long) =
        dao.deleteById(id)
}
