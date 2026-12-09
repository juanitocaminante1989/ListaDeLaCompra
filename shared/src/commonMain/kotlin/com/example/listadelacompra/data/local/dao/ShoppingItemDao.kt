package com.example.listadelacompra.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.NutritionColumns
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
            "FROM list_items li INNER JOIN products i ON i.id = li.itemId WHERE li.listId = :listId ORDER BY i.id ASC"
    )
    abstract fun getForList(listId: Long): Flow<List<ShoppingItemRow>>

    @Query(
        "SELECT i.id, li.listId, i.name, li.quantity, i.unit, li.isChecked, i.categoryId, i.createdAt " +
            "FROM list_items li INNER JOIN products i ON i.id = li.itemId ORDER BY i.id ASC"
    )
    abstract fun getAllInLists(): Flow<List<ShoppingItemRow>>

    @Query("SELECT * FROM products ORDER BY id ASC")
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

    @Query("UPDATE products SET name = :name, unit = :unit, categoryId = :categoryId WHERE id = :id")
    abstract suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?)

    @Query("UPDATE list_items SET quantity = :quantity WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun setQuantity(listId: Long, itemId: Long, quantity: Int)

    @Query("UPDATE list_items SET isChecked = :isChecked WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun updateChecked(listId: Long, itemId: Long, isChecked: Boolean)

    @Query("UPDATE list_items SET isChecked = :isChecked WHERE listId = :listId")
    abstract suspend fun updateAllChecked(listId: Long, isChecked: Boolean)

    @Query("UPDATE list_items SET isChecked = 0 WHERE itemId IN (:itemIds)")
    abstract suspend fun uncheckInAllLists(itemIds: Collection<Long>)

    @Query("SELECT * FROM list_items WHERE listId = :listId")
    abstract suspend fun getListItemsOf(listId: Long): List<ListItemEntity>

    @Query("UPDATE products SET unit = :unit WHERE id = :id")
    abstract suspend fun updateItemUnit(id: Long, unit: ItemUnit)

    @Query(
        "UPDATE products SET offCode = :offCode, offName = :offName, offBrand = :offBrand, " +
            "energyKcal = :energyKcal, fat = :fat, saturatedFat = :saturatedFat, carbohydrates = :carbohydrates, " +
            "sugars = :sugars, fiber = :fiber, proteins = :proteins, salt = :salt WHERE id = :id"
    )
    protected abstract suspend fun updateNutritionColumns(
        id: Long, offCode: String?, offName: String?, offBrand: String?, energyKcal: Double?, fat: Double?,
        saturatedFat: Double?, carbohydrates: Double?, sugars: Double?, fiber: Double?, proteins: Double?, salt: Double?
    )

    @Query(
        "UPDATE supermarket_items SET offCode = :offCode, offName = :offName, offBrand = :offBrand, " +
            "energyKcal = :energyKcal, fat = :fat, saturatedFat = :saturatedFat, carbohydrates = :carbohydrates, " +
            "sugars = :sugars, fiber = :fiber, proteins = :proteins, salt = :salt, nutritionFromStore = :fromStore " +
            "WHERE itemId = :itemId AND supermarketId = :supermarketId"
    )
    protected abstract suspend fun updateSupermarketNutritionColumns(
        itemId: Long, supermarketId: Long, offCode: String?, offName: String?, offBrand: String?, energyKcal: Double?,
        fat: Double?, saturatedFat: Double?, carbohydrates: Double?, sugars: Double?, fiber: Double?, proteins: Double?,
        salt: Double?, fromStore: Boolean
    )

    /**
     * Sets the Open Food Facts columns of the item [id], its general ones when [supermarketId] is
     * null or those of the item in that supermarket (nothing if it isn't sold there); null
     * [nutrition] empties them all. In a supermarket, [fromStore] says whether they came from the
     * linked EasyCompra product (which may then change them) or were chosen by the user.
     */
    suspend fun updateNutrition(id: Long, supermarketId: Long?, nutrition: NutritionColumns?, fromStore: Boolean = false) {
        val n = nutrition ?: NutritionColumns()
        if (supermarketId == null) {
            updateNutritionColumns(
                id, n.offCode, n.offName, n.offBrand, n.energyKcal, n.fat,
                n.saturatedFat, n.carbohydrates, n.sugars, n.fiber, n.proteins, n.salt
            )
        } else {
            updateSupermarketNutritionColumns(
                id, supermarketId, n.offCode, n.offName, n.offBrand, n.energyKcal, n.fat,
                n.saturatedFat, n.carbohydrates, n.sugars, n.fiber, n.proteins, n.salt, fromStore
            )
        }
    }

    /**
     * Sets the price of the item [itemId] in the supermarket [supermarketId] (nothing if it isn't
     * sold there); null [price] empties it. [fromStore] says whether it came from the linked
     * EasyCompra product (which may then change it) or was set by the user.
     */
    @Query(
        "UPDATE supermarket_items SET price = :price, priceGrams = :priceGrams, priceDate = :priceDate, " +
            "priceFromStore = :fromStore WHERE itemId = :itemId AND supermarketId = :supermarketId"
    )
    abstract suspend fun updatePrice(
        itemId: Long, supermarketId: Long, price: Double?, priceGrams: Double?, priceDate: Long?, fromStore: Boolean
    )

    /**
     * Links the item [itemId] in the supermarket [supermarketId] to the EasyCompra product [productId]
     * of the chain [chain], called [productName]; all null unlink it, and then neither the price nor
     * the product count as coming from it any more.
     */
    @Query(
        "UPDATE supermarket_items SET storeChain = :chain, storeProductId = :productId, storeProductName = :productName, " +
            "priceFromStore = CASE WHEN :productId IS NULL THEN 0 ELSE priceFromStore END, " +
            "nutritionFromStore = CASE WHEN :productId IS NULL THEN 0 ELSE nutritionFromStore END " +
            "WHERE itemId = :itemId AND supermarketId = :supermarketId"
    )
    abstract suspend fun updateStoreLink(itemId: Long, supermarketId: Long, chain: String?, productId: String?, productName: String?)

    @Query("SELECT id FROM products WHERE name = :name COLLATE NOCASE ORDER BY id ASC")
    abstract suspend fun findIdsByName(name: String): List<Long>

    @Query("SELECT * FROM purchases WHERE itemId = :itemId ORDER BY purchasedAt DESC, id DESC")
    abstract fun getPurchases(itemId: Long): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases")
    abstract suspend fun getAllPurchases(): List<PurchaseEntity>

    @Query("SELECT * FROM purchases ORDER BY purchasedAt DESC, id DESC")
    abstract fun observeAllPurchases(): Flow<List<PurchaseEntity>>

    @Insert
    abstract suspend fun insertPurchase(purchase: PurchaseEntity)

    @Query("DELETE FROM purchases WHERE id = :id")
    abstract suspend fun deletePurchase(id: Long)

    @Query("DELETE FROM purchases WHERE itemId = :itemId")
    abstract suspend fun deletePurchasesOfItem(itemId: Long)

    @Query("DELETE FROM list_items WHERE listId = :listId AND itemId = :itemId")
    abstract suspend fun removeFromList(listId: Long, itemId: Long)

    @Query("DELETE FROM products WHERE id = :id")
    abstract suspend fun deleteItem(id: Long)

    @Query("SELECT listId FROM list_items WHERE itemId = :itemId")
    abstract suspend fun getListIds(itemId: Long): List<Long>

    @Query("DELETE FROM supermarket_items WHERE supermarketId = :supermarketId AND itemId = :itemId")
    abstract suspend fun removeFromSupermarket(supermarketId: Long, itemId: Long)

    @Query("SELECT supermarketId FROM supermarket_items WHERE itemId = :itemId")
    abstract suspend fun getSupermarketIds(itemId: Long): List<Long>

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
     * [supermarketIds] (none is fine for both). Returns its id.
     */
    @Transaction
    open suspend fun createItem(
        name: String,
        unit: ItemUnit,
        categoryId: Long?,
        listIds: Set<Long>,
        supermarketIds: Set<Long>,
        now: Long
    ): Long {
        val id = insertItem(ItemEntity(name = name, unit = unit, categoryId = categoryId, createdAt = now))
        listIds.forEach { insertListItem(ListItemEntity(listId = it, itemId = id, quantity = 1)) }
        supermarketIds.forEach { insertSupermarketItem(SupermarketItemEntity(supermarketId = it, itemId = id)) }
        return id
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
