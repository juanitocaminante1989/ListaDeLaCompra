package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.StoreProduct
import kotlinx.coroutines.flow.Flow

/**
 * Items on their own (the catalogue) and the record of when they were bought. Items as members of
 * lists are handled by [ShoppingItemRepository].
 */
interface ItemRepository {
    fun getItems(): Flow<List<Item>>
    /** Ids of the items called [name], ignoring case, the oldest first. */
    suspend fun findItemIdsByName(name: String): List<Long>
    /** Every time the item was bought, the most recent first. */
    fun getPurchases(itemId: Long): Flow<List<Purchase>>
    /** Every purchase of every item, in no particular order. */
    suspend fun getAllPurchases(): List<Purchase>
    /** Every purchase of every item, the most recent first, updated as they change. */
    fun observeAllPurchases(): Flow<List<Purchase>>
    /** Records that [itemId] was bought from the list [listId] at [purchasedAt]. */
    suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long)
    /** Deletes one purchase record; the item and its lists are left as they are. */
    suspend fun deletePurchase(id: Long)
    /** Deletes every purchase record of [itemId]; the item and its lists are left as they are. */
    suspend fun deletePurchasesOfItem(itemId: Long)
    /** Creates the item, created now, in each of [listIds] with quantity 1. Returns its id. */
    suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>): Long
    suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>)
    /** Changes the item's own fields; its lists and supermarkets are left as they are. */
    suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?)
    suspend fun setItemUnit(id: Long, unit: ItemUnit)
    /**
     * Links the item to the Open Food Facts [product], keeping its values; null unlinks it. With a
     * [supermarketId], only for that supermarket, as chosen by the user (a linked EasyCompra product
     * no longer changes it), and nothing happens if the item isn't sold there.
     */
    suspend fun setItemNutrition(id: Long, supermarketId: Long?, product: NutritionProduct?)
    /**
     * Sets what the item costs in the supermarket [supermarketId], as set by the user (a linked
     * EasyCompra product no longer changes it); null removes it. Nothing happens if the item isn't
     * sold there.
     */
    suspend fun setItemPrice(id: Long, supermarketId: Long, price: ItemPrice?)

    /**
     * Links the item [id] in the supermarket [supermarketId] to the EasyCompra [product], or unlinks
     * it when null (its price and product there are kept, as the user's).
     */
    suspend fun setStoreLink(id: Long, supermarketId: Long, product: StoreProduct?)

    /** Sets the price of the item [id] in the supermarket [supermarketId], taken from its EasyCompra product. */
    suspend fun setStorePrice(id: Long, supermarketId: Long, price: ItemPrice)

    /** Sets the product of the item [id] in the supermarket [supermarketId], taken from its EasyCompra product. */
    suspend fun setStoreNutrition(id: Long, supermarketId: Long, product: NutritionProduct)

    /** Deletes the item, taking it out of every list and supermarket. */
    suspend fun deleteItem(id: Long)
}
