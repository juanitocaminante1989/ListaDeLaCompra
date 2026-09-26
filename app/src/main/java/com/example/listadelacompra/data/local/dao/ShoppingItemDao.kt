package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.listadelacompra.data.local.entity.ShoppingItemEntity
import com.example.listadelacompra.domain.model.ItemUnit
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingItemDao {

    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY id ASC")
    fun getForList(listId: Long): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items ORDER BY id ASC")
    fun getAll(): Flow<List<ShoppingItemEntity>>

    @Insert
    suspend fun insert(shoppingItem: ShoppingItemEntity): Long

    @Query("UPDATE shopping_items SET name = :name, quantity = :quantity, unit = :unit, categoryId = :categoryId WHERE id = :id")
    suspend fun update(id: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?)

    @Query("UPDATE shopping_items SET isChecked = :isChecked WHERE id = :id")
    suspend fun setChecked(id: Long, isChecked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}
