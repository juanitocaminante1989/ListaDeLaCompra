package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow

interface ShoppingItemRepository {
    fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>>
    suspend fun addShoppingItem(listId: Long, name: String, quantity: Int)
    suspend fun updateShoppingItem(id: Long, name: String, quantity: Int)
    suspend fun setShoppingItemChecked(id: Long, isChecked: Boolean)
    suspend fun deleteShoppingItem(id: Long)
}
