package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.Flow

/** Shopping lists (the `shopping_lists` table), the newest first. */
@Dao
interface ShoppingListDao {

    @Query("SELECT * FROM shopping_lists ORDER BY createdAt DESC")
    fun getAll(): Flow<List<ShoppingListEntity>>

    @Insert
    suspend fun insert(shoppingList: ShoppingListEntity): Long

    @Query("UPDATE shopping_lists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM shopping_lists WHERE id = :id")
    suspend fun deleteById(id: Long)
}
