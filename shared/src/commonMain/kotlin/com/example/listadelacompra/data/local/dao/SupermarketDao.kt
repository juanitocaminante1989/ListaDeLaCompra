package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import kotlinx.coroutines.flow.Flow

/** Supermarkets (the `supermarkets` table) and the items each one has (the `supermarket_items` table). */
@Dao
abstract class SupermarketDao {

    @Query("SELECT * FROM supermarkets ORDER BY name COLLATE NOCASE ASC")
    abstract fun getAll(): Flow<List<SupermarketEntity>>

    @Query("SELECT * FROM supermarket_items")
    abstract fun getSupermarketItems(): Flow<List<SupermarketItemEntity>>

    @Insert
    abstract suspend fun insert(supermarket: SupermarketEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSupermarketItem(supermarketItem: SupermarketItemEntity)

    @Query("UPDATE supermarkets SET name = :name WHERE id = :id")
    abstract suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM supermarkets WHERE id = :id")
    abstract suspend fun deleteById(id: Long)

    @Query("DELETE FROM supermarket_items WHERE supermarketId = :supermarketId AND itemId = :itemId")
    abstract suspend fun deleteSupermarketItem(supermarketId: Long, itemId: Long)

    @Query("SELECT itemId FROM supermarket_items WHERE supermarketId = :supermarketId")
    abstract suspend fun getItemIds(supermarketId: Long): List<Long>

    @Transaction
    open suspend fun create(name: String, itemIds: Set<Long>): Long {
        val id = insert(SupermarketEntity(name = name))
        itemIds.forEach { insertSupermarketItem(SupermarketItemEntity(supermarketId = id, itemId = it)) }
        return id
    }

    /** Renames the supermarket and makes it have exactly [itemIds]. */
    @Transaction
    open suspend fun update(id: Long, name: String, itemIds: Set<Long>) {
        rename(id, name)
        val current = getItemIds(id).toSet()
        (current - itemIds).forEach { deleteSupermarketItem(id, it) }
        (itemIds - current).forEach { insertSupermarketItem(SupermarketItemEntity(supermarketId = id, itemId = it)) }
    }
}
