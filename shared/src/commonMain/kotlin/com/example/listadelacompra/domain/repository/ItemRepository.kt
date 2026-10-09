package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.Purchase
import kotlinx.coroutines.flow.Flow

interface ItemRepository {
    fun getItems(): Flow<List<Item>>
    /** Every time the item was bought, the most recent first. */
    fun getPurchases(itemId: Long): Flow<List<Purchase>>
    /** Every purchase of every item, in no particular order. */
    suspend fun getAllPurchases(): List<Purchase>
    /** Deletes one purchase record; the item and its lists are left as they are. */
    suspend fun deletePurchase(id: Long)
    suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)
    suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)
    /** Deletes the item, taking it out of every list and supermarket. */
    suspend fun deleteItem(id: Long)
}
