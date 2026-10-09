package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity

/** Reads every table at once and replaces them all, keeping the ids, to export and import the data. */
@Dao
abstract class BackupDao {

    @Query("SELECT * FROM shopping_lists ORDER BY id ASC")
    abstract suspend fun getLists(): List<ShoppingListEntity>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    abstract suspend fun getCategories(): List<CategoryEntity>

    @Query("SELECT * FROM items ORDER BY id ASC")
    abstract suspend fun getItems(): List<ItemEntity>

    @Query("SELECT * FROM list_items")
    abstract suspend fun getListItems(): List<ListItemEntity>

    @Query("SELECT * FROM supermarkets ORDER BY id ASC")
    abstract suspend fun getSupermarkets(): List<SupermarketEntity>

    @Query("SELECT * FROM supermarket_items")
    abstract suspend fun getSupermarketItems(): List<SupermarketItemEntity>

    @Query("SELECT * FROM purchases ORDER BY id ASC")
    abstract suspend fun getPurchases(): List<PurchaseEntity>

    @Insert
    abstract suspend fun insertLists(lists: List<ShoppingListEntity>)

    @Insert
    abstract suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert
    abstract suspend fun insertItems(items: List<ItemEntity>)

    @Insert
    abstract suspend fun insertListItems(listItems: List<ListItemEntity>)

    @Insert
    abstract suspend fun insertSupermarkets(supermarkets: List<SupermarketEntity>)

    @Insert
    abstract suspend fun insertSupermarketItems(supermarketItems: List<SupermarketItemEntity>)

    @Insert
    abstract suspend fun insertPurchases(purchases: List<PurchaseEntity>)

    /** Purchases and the cross tables can't exist without the rows these point to. */
    @Query(
        "SELECT NOT EXISTS (SELECT 1 FROM shopping_lists) AND NOT EXISTS (SELECT 1 FROM categories) " +
            "AND NOT EXISTS (SELECT 1 FROM items) AND NOT EXISTS (SELECT 1 FROM supermarkets)"
    )
    abstract suspend fun isEmpty(): Boolean

    @Query("DELETE FROM purchases")
    abstract suspend fun deletePurchases()

    @Query("DELETE FROM supermarket_items")
    abstract suspend fun deleteSupermarketItems()

    @Query("DELETE FROM list_items")
    abstract suspend fun deleteListItems()

    @Query("DELETE FROM supermarkets")
    abstract suspend fun deleteSupermarkets()

    @Query("DELETE FROM items")
    abstract suspend fun deleteItems()

    @Query("DELETE FROM categories")
    abstract suspend fun deleteCategories()

    @Query("DELETE FROM shopping_lists")
    abstract suspend fun deleteLists()

    /**
     * Deletes everything and inserts the given rows, children after their parents. A row pointing
     * to a missing parent fails the foreign key and rolls the whole import back.
     */
    @Transaction
    open suspend fun replaceAll(
        lists: List<ShoppingListEntity>,
        categories: List<CategoryEntity>,
        items: List<ItemEntity>,
        listItems: List<ListItemEntity>,
        supermarkets: List<SupermarketEntity>,
        supermarketItems: List<SupermarketItemEntity>,
        purchases: List<PurchaseEntity>
    ) {
        deletePurchases()
        deleteSupermarketItems()
        deleteListItems()
        deleteSupermarkets()
        deleteItems()
        deleteCategories()
        deleteLists()

        insertAll(lists, categories, items, listItems, supermarkets, supermarketItems, purchases)
    }

    /**
     * Inserts the given rows, as [replaceAll], only if there is no data yet; checked in the same
     * transaction so nothing written meanwhile is mixed with them. Returns whether they were inserted.
     */
    @Transaction
    open suspend fun insertAllIfEmpty(
        lists: List<ShoppingListEntity>,
        categories: List<CategoryEntity>,
        items: List<ItemEntity>,
        listItems: List<ListItemEntity>,
        supermarkets: List<SupermarketEntity>,
        supermarketItems: List<SupermarketItemEntity>,
        purchases: List<PurchaseEntity>
    ): Boolean {
        if (!isEmpty()) return false
        insertAll(lists, categories, items, listItems, supermarkets, supermarketItems, purchases)
        return true
    }

    private suspend fun insertAll(
        lists: List<ShoppingListEntity>,
        categories: List<CategoryEntity>,
        items: List<ItemEntity>,
        listItems: List<ListItemEntity>,
        supermarkets: List<SupermarketEntity>,
        supermarketItems: List<SupermarketItemEntity>,
        purchases: List<PurchaseEntity>
    ) {
        insertLists(lists)
        insertCategories(categories)
        insertItems(items)
        insertListItems(listItems)
        insertSupermarkets(supermarkets)
        insertSupermarketItems(supermarketItems)
        insertPurchases(purchases)
    }
}
