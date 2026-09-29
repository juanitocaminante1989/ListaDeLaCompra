package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import kotlinx.coroutines.flow.Flow

interface ItemRepository {
    fun getItems(): Flow<List<Item>>
    suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)
    suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)
    /** Deletes the item, taking it out of every list and supermarket. */
    suspend fun deleteItem(id: Long)
}
