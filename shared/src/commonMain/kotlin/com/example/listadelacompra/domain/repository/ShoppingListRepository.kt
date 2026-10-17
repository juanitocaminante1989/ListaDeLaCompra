package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.ShoppingList
import kotlinx.coroutines.flow.Flow

/** The shopping lists. */
interface ShoppingListRepository {
    fun getShoppingLists(): Flow<List<ShoppingList>>
    suspend fun createShoppingList(name: String): Long
    suspend fun renameShoppingList(id: Long, name: String)
    suspend fun deleteShoppingList(id: Long)
}
