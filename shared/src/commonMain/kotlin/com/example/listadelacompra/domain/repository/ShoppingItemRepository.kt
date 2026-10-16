package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingItem
import kotlinx.coroutines.flow.Flow

/** Items as members of lists. Items on their own are handled by [ItemRepository]. */
interface ShoppingItemRepository {
    fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>>
    /** Every item of every list; an item in two lists appears twice. */
    fun getAllShoppingItems(): Flow<List<ShoppingItem>>
    /** Whether each item of the list (by id) is bought; items not in the list are left out. */
    suspend fun getCheckedStates(listId: Long): Map<Long, Boolean>
    /** Adds each item of [quantities] (item id to quantity) to the list; those already in it are left as they are. */
    suspend fun addItemsToList(listId: Long, quantities: Map<Long, Int>)
    suspend fun updateShoppingItem(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?)
    /** Marks the item as bought or not bought in the list. */
    suspend fun setShoppingItemChecked(listId: Long, itemId: Long, isChecked: Boolean)
    /** Marks every item of the list as bought or not bought. */
    suspend fun setAllShoppingItemsChecked(listId: Long, isChecked: Boolean)
    /** Marks each of [itemIds] as not bought in every list it is in. */
    suspend fun setUnboughtInAllLists(itemIds: Collection<Long>)
    /** Takes the item out of the list; the item itself is kept. */
    suspend fun removeShoppingItem(listId: Long, itemId: Long)
}
