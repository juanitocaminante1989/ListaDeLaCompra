package com.example.listadelacompra.domain.usecase.fakes

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock
import kotlin.time.Instant

/** Runs the block as is: the in-memory fakes have nothing to roll back. */
object DirectTransactionRunner : TransactionRunner {
    override suspend fun <R> run(block: suspend () -> R): R = block()
}

/** A clock that always says [millis]; tests move it by hand. */
class FakeClock(var millis: Long = 0) : Clock {
    override fun now(): Instant = Instant.fromEpochMilliseconds(millis)
}

/** Membership of an item in a list, as kept by [InMemoryItems]. */
data class ListEntry(val quantity: Int, val isChecked: Boolean = false)

/** Items, the lists they are in and their purchases, kept in memory like the database would. */
class InMemoryItems : ItemRepository, ShoppingItemRepository {
    val items = mutableListOf<Item>()
    /** List id to (item id to membership). */
    val lists = mutableMapOf<Long, MutableMap<Long, ListEntry>>()
    val purchases = mutableListOf<Purchase>()

    fun item(id: Long): Item = items.single { it.id == id }

    fun addItem(name: String, unit: ItemUnit = ItemUnit.UNITS, categoryId: Long? = null): Long =
        (items.maxOfOrNull { it.id } ?: 0L).plus(1).also { items += Item(id = it, name = name, unit = unit, categoryId = categoryId) }

    fun putInList(listId: Long, itemId: Long, quantity: Int = 1, isChecked: Boolean = false) {
        lists.getOrPut(listId) { mutableMapOf() }[itemId] = ListEntry(quantity, isChecked)
    }

    private fun replace(id: Long, change: (Item) -> Item) {
        val index = items.indexOfFirst { it.id == id }
        items[index] = change(items[index])
    }

    override fun getItems(): Flow<List<Item>> = flowOf(items.toList())

    override suspend fun findItemIdsByName(name: String): List<Long> =
        items.filter { it.name.equals(name, ignoreCase = true) }.map { it.id }.sorted()

    override fun getPurchases(itemId: Long): Flow<List<Purchase>> = flowOf(purchases.filter { it.itemId == itemId })

    override suspend fun getAllPurchases(): List<Purchase> = purchases.toList()

    override suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long) {
        purchases += Purchase(id = purchases.size + 1L, itemId = itemId, listId = listId, purchasedAt = purchasedAt)
    }

    override suspend fun deletePurchase(id: Long) {
        purchases.removeAll { it.id == id }
    }

    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>): Long {
        val id = addItem(name, unit, categoryId)
        replace(id) { it.copy(supermarketIds = supermarketIds) }
        listIds.forEach { putInList(it, id) }
        return id
    }

    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) {
        updateItemDetails(id, name, unit, categoryId)
        replace(id) { it.copy(supermarketIds = supermarketIds) }
    }

    override suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?) =
        replace(id) { it.copy(name = name, unit = unit, categoryId = categoryId) }

    override suspend fun setItemUnit(id: Long, unit: ItemUnit) = replace(id) { it.copy(unit = unit) }

    override suspend fun deleteItem(id: Long) {
        items.removeAll { it.id == id }
        lists.values.forEach { it.remove(id) }
    }

    override fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>> = flowOf(
        lists[listId].orEmpty().map { (itemId, entry) ->
            val item = item(itemId)
            ShoppingItem(id = itemId, listId = listId, name = item.name, quantity = entry.quantity, unit = item.unit, isChecked = entry.isChecked)
        }
    )

    override fun getAllShoppingItems(): Flow<List<ShoppingItem>> = flowOf(emptyList())

    override suspend fun getCheckedStates(listId: Long): Map<Long, Boolean> =
        lists[listId].orEmpty().mapValues { it.value.isChecked }

    override suspend fun addItemsToList(listId: Long, quantities: Map<Long, Int>) {
        val list = lists.getOrPut(listId) { mutableMapOf() }
        quantities.forEach { (itemId, quantity) -> if (itemId !in list) list[itemId] = ListEntry(quantity) }
    }

    override suspend fun updateShoppingItem(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        updateItemDetails(itemId, name, unit, categoryId)
        lists.getValue(listId)[itemId] = lists.getValue(listId).getValue(itemId).copy(quantity = quantity)
    }

    override suspend fun setShoppingItemChecked(listId: Long, itemId: Long, isChecked: Boolean) {
        val list = lists[listId] ?: return
        list[itemId]?.let { list[itemId] = it.copy(isChecked = isChecked) }
    }

    override suspend fun setAllShoppingItemsChecked(listId: Long, isChecked: Boolean) {
        lists[listId]?.entries?.forEach { it.setValue(it.value.copy(isChecked = isChecked)) }
    }

    override suspend fun removeShoppingItem(listId: Long, itemId: Long) {
        lists[listId]?.remove(itemId)
    }
}
