package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.ShoppingItemRow
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity
import com.example.listadelacompra.domain.model.ItemUnit
import kotlinx.coroutines.flow.Flow

/**
 * Items (the `items` table), their membership in lists (the `list_items` table), the
 * supermarkets they are in (the `supermarket_items` table) and when they were bought (the `purchases` table).
 */
@Dao
abstract class ShoppingItemDao {

    @Query(
        "SELECT i.id, li.listId, i.name, li.quantity, i.unit, li.isChecked, i.categoryId, i.createdAt " +
            "FROM list_items li INNER JOIN items i ON i.id = li.itemId WHERE li.listId = :listId ORDER BY i.id ASC"
    )
    abstract fun getForList(listId: Long): Flow<List<ShoppingItemRow>>

    @Query(
        "SELECT i.id, li.listId, i.name, li.quantity, i.unit, li.isChecked, i.categoryId, i.createdAt " +
            "FROM list_items li INNER JOIN items i ON i.id = li.itemId ORDER BY i.id ASC"
    )
    abstract fun getAllInLists(): Flow<List<ShoppingItemRow>>

    @Query("SELECT * FROM items ORDER BY id ASC")
    abstract fun getItems(): Flow<List<ItemEntity>>

    @Query("SELECT * FROM list_items")
    abstract fun getListItems(): Flow<List<ListItemEntity>>

    @Query("SELECT * FROM supermarket_items")
    abstract fun getSupermarketItems(): Flow<List<SupermarketItemEntity>>

    @Insert
    abstract suspend fun insertItem(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertListItem(listItem: ListItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertSupermarketItem(supermarketItem: SupermarketItemEntity)

    @Query("UPDATE items SET name = :name, unit = :unit, categoryId = :categoryId WHERE id = :id")
    abstract suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?)

    @Query("UPDATE list_items SET quantity = :quantity WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun setQuantity(listId: Long, itemId: Long, quantity: Int)

    @Query("UPDATE list_items SET isChecked = :isChecked WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun updateChecked(listId: Long, itemId: Long, isChecked: Boolean)

    @Query("UPDATE list_items SET isChecked = :isChecked WHERE listId = :listId")
    abstract suspend fun updateAllChecked(listId: Long, isChecked: Boolean)

    @Query("SELECT isChecked FROM list_items WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun isChecked(listId: Long, itemId: Long): Boolean?

    @Query("SELECT * FROM purchases WHERE itemId = :itemId ORDER BY purchasedAt DESC, id DESC")
    abstract fun getPurchases(itemId: Long): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases")
    abstract suspend fun getAllPurchases(): List<PurchaseEntity>

    @Insert
    abstract suspend fun insertPurchase(purchase: PurchaseEntity)

    @Query("DELETE FROM purchases WHERE id = :id")
    abstract suspend fun deletePurchase(id: Long)

    @Query(
        "INSERT INTO purchases (itemId, listId, purchasedAt) " +
            "SELECT itemId, listId, :purchasedAt FROM list_items WHERE listId = :listId AND isChecked = 0"
    )
    abstract suspend fun insertPurchasesForUnchecked(listId: Long, purchasedAt: Long)

    /** Marks the item as bought or not in the list, recording a purchase when it becomes bought. */
    @Transaction
    open suspend fun setChecked(listId: Long, itemId: Long, isChecked: Boolean, now: Long) {
        if (isChecked && isChecked(listId, itemId) == false) {
            insertPurchase(PurchaseEntity(itemId = itemId, listId = listId, purchasedAt = now))
        }
        updateChecked(listId, itemId, isChecked)
    }

    /** Like [setChecked] for every item of the list; only the items not bought yet get a purchase. */
    @Transaction
    open suspend fun setAllChecked(listId: Long, isChecked: Boolean, now: Long) {
        if (isChecked) insertPurchasesForUnchecked(listId, now)
        updateAllChecked(listId, isChecked)
    }

    @Query("DELETE FROM list_items WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun removeFromList(listId: Long, itemId: Long)

    @Query("DELETE FROM items WHERE id = :id")
    abstract suspend fun deleteItem(id: Long)

    @Query("SELECT listId FROM list_items WHERE itemId = :itemId")
    abstract suspend fun getListIds(itemId: Long): List<Long>

    @Query("DELETE FROM supermarket_items WHERE supermarketId = :supermarketId AND itemId = :itemId")
    abstract suspend fun removeFromSupermarket(supermarketId: Long, itemId: Long)

    @Query("SELECT supermarketId FROM supermarket_items WHERE itemId = :itemId")
    abstract suspend fun getSupermarketIds(itemId: Long): List<Long>

    @Query(
        "SELECT id FROM items WHERE name = :name COLLATE NOCASE " +
            "AND id NOT IN (SELECT itemId FROM list_items WHERE listId = :listId) ORDER BY id ASC LIMIT 1"
    )
    abstract suspend fun findIdByNameNotInList(name: String, listId: Long): Long?

    /**
     * Adds an item to a list. [itemId] is the existing item the user picked; without it, an
     * existing item with the same name that isn't in the list yet is reused, so typing the name
     * instead of picking the suggestion doesn't create a duplicate. Otherwise a new item is created
     * at [now].
     */
    @Transaction
    open suspend fun addToList(
        listId: Long,
        itemId: Long?,
        name: String,
        quantity: Int,
        unit: ItemUnit,
        categoryId: Long?,
        now: Long
    ) {
        val existingId = itemId ?: findIdByNameNotInList(name, listId)
        val id = if (existingId != null) {
            updateItem(existingId, name, unit, categoryId)
            existingId
        } else {
            insertItem(ItemEntity(name = name, unit = unit, categoryId = categoryId, createdAt = now))
        }
        insertListItem(ListItemEntity(listId = listId, itemId = id, quantity = quantity))
    }

    /**
     * Adds each item of [quantities] to the list with its quantity. Items already in the list are
     * left as they are.
     */
    @Transaction
    open suspend fun addItemsToList(listId: Long, quantities: Map<Long, Int>) {
        quantities.forEach { (itemId, quantity) ->
            insertListItem(ListItemEntity(listId = listId, itemId = itemId, quantity = quantity))
        }
    }

    @Transaction
    open suspend fun updateInList(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        updateItem(itemId, name, unit, categoryId)
        setQuantity(listId, itemId, quantity)
    }

    /**
     * Creates an item at [now], adding it with quantity 1 to each of [listIds] and to each of
     * [supermarketIds] (none is fine for both).
     */
    @Transaction
    open suspend fun createItem(
        name: String,
        unit: ItemUnit,
        categoryId: Long?,
        listIds: Set<Long>,
        supermarketIds: Set<Long>,
        now: Long
    ) {
        val id = insertItem(ItemEntity(name = name, unit = unit, categoryId = categoryId, createdAt = now))
        listIds.forEach { insertListItem(ListItemEntity(listId = it, itemId = id, quantity = 1)) }
        supermarketIds.forEach { insertSupermarketItem(SupermarketItemEntity(supermarketId = it, itemId = id)) }
    }

    /**
     * Updates an item and makes it belong to exactly [listIds] and [supermarketIds]. Lists it
     * already was in keep their quantity and bought state; newly added lists get quantity 1.
     */
    @Transaction
    open suspend fun updateItemAndLists(
        id: Long,
        name: String,
        unit: ItemUnit,
        categoryId: Long?,
        listIds: Set<Long>,
        supermarketIds: Set<Long>
    ) {
        updateItem(id, name, unit, categoryId)
        val currentLists = getListIds(id).toSet()
        (currentLists - listIds).forEach { removeFromList(it, id) }
        (listIds - currentLists).forEach { insertListItem(ListItemEntity(listId = it, itemId = id, quantity = 1)) }
        val currentSupermarkets = getSupermarketIds(id).toSet()
        (currentSupermarkets - supermarketIds).forEach { removeFromSupermarket(it, id) }
        (supermarketIds - currentSupermarkets).forEach {
            insertSupermarketItem(SupermarketItemEntity(supermarketId = it, itemId = id))
        }
    }
}
