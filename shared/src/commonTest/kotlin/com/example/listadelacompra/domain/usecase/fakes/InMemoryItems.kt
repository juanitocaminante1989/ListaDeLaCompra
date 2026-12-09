package com.example.listadelacompra.domain.usecase.fakes

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.StoreLink
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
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

/**
 * Items, the lists they are in and their purchases, kept in memory like the database would. Its
 * flows emit again after every change, as Room's do.
 */
class InMemoryItems : ItemRepository, ShoppingItemRepository {
    val items = mutableListOf<Item>()
    /** List id to (item id to membership). */
    val lists = mutableMapOf<Long, MutableMap<Long, ListEntry>>()
    val purchases = mutableListOf<Purchase>()

    private val version = MutableStateFlow(0)

    private fun changed() {
        version.value++
    }

    private fun <T> observe(read: () -> T): Flow<T> = version.map { read() }

    fun item(id: Long): Item = items.single { it.id == id }

    fun addItem(
        name: String,
        unit: ItemUnit = ItemUnit.UNITS,
        categoryId: Long? = null,
        supermarketIds: Set<Long> = emptySet(),
        createdAt: Long = 0
    ): Long {
        val id = (items.maxOfOrNull { it.id } ?: 0L) + 1
        items += Item(id = id, name = name, unit = unit, categoryId = categoryId, supermarketIds = supermarketIds, createdAt = createdAt)
        changed()
        return id
    }

    fun putInList(listId: Long, itemId: Long, quantity: Int = 1, isChecked: Boolean = false) {
        lists.getOrPut(listId) { mutableMapOf() }[itemId] = ListEntry(quantity, isChecked)
        changed()
    }

    private fun replace(id: Long, change: (Item) -> Item) {
        val index = items.indexOfFirst { it.id == id }
        items[index] = change(items[index])
        changed()
    }

    private fun listIdsOf(itemId: Long): Set<Long> = lists.filterValues { itemId in it }.keys

    private fun shoppingItem(listId: Long, itemId: Long, entry: ListEntry): ShoppingItem {
        val item = item(itemId)
        return ShoppingItem(
            id = itemId, listId = listId, name = item.name, quantity = entry.quantity, unit = item.unit,
            isChecked = entry.isChecked, categoryId = item.categoryId, createdAt = item.createdAt
        )
    }

    override fun getItems(): Flow<List<Item>> = observe { items.map { it.copy(listIds = listIdsOf(it.id)) } }

    override suspend fun findItemIdsByName(name: String): List<Long> =
        items.filter { it.name.equals(name, ignoreCase = true) }.map { it.id }.sorted()

    override fun getPurchases(itemId: Long): Flow<List<Purchase>> = observe { purchases.filter { it.itemId == itemId } }

    override suspend fun getAllPurchases(): List<Purchase> = purchases.toList()

    override fun observeAllPurchases(): Flow<List<Purchase>> = observe { purchases.sortedByDescending { it.purchasedAt } }

    override suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long) {
        purchases += Purchase(id = purchases.size + 1L, itemId = itemId, listId = listId, purchasedAt = purchasedAt)
        changed()
    }

    override suspend fun deletePurchase(id: Long) {
        purchases.removeAll { it.id == id }
        changed()
    }

    override suspend fun deletePurchasesOfItem(itemId: Long) {
        purchases.removeAll { it.itemId == itemId }
        changed()
    }

    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>): Long {
        val id = addItem(name, unit, categoryId, supermarketIds)
        listIds.forEach { putInList(it, id) }
        return id
    }

    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) {
        // As in the database, the product of a supermarket goes with the item's link to it.
        replace(id) {
            it.copy(
                name = name, unit = unit, categoryId = categoryId, supermarketIds = supermarketIds,
                supermarketNutrition = it.supermarketNutrition.filterKeys { key -> key in supermarketIds }
            )
        }
        lists.forEach { (listId, list) -> if (listId !in listIds) list.remove(id) }
        listIds.forEach { listId -> lists.getOrPut(listId) { mutableMapOf() }.getOrPut(id) { ListEntry(1) } }
        changed()
    }

    override suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?) =
        replace(id) { it.copy(name = name, unit = unit, categoryId = categoryId) }

    override suspend fun setItemUnit(id: Long, unit: ItemUnit) = replace(id) { it.copy(unit = unit) }

    override suspend fun setItemNutrition(id: Long, supermarketId: Long?, product: NutritionProduct?) = replace(id) { item ->
        when {
            supermarketId == null -> item.copy(nutrition = product)
            supermarketId !in item.supermarketIds -> item
            else -> item.withNutrition(supermarketId, product).withStoreFlags(supermarketId) { it.copy(nutritionFromStore = false) }
        }
    }

    override suspend fun setItemPrice(id: Long, supermarketId: Long, price: ItemPrice?) = replace(id) { item ->
        when {
            supermarketId !in item.supermarketIds -> item
            else -> item.withPrice(supermarketId, price).withStoreFlags(supermarketId) { it.copy(priceFromStore = false) }
        }
    }

    override suspend fun setStoreLink(id: Long, supermarketId: Long, product: StoreProduct?) = replace(id) { item ->
        when {
            supermarketId !in item.supermarketIds -> item
            product == null -> item.copy(supermarketStoreLinks = item.supermarketStoreLinks - supermarketId)
            else -> {
                // As in the database, linking again keeps whether the price and product came from it.
                val old = item.supermarketStoreLinks[supermarketId]
                val link = StoreLink(
                    product.chain, product.id, product.name,
                    priceFromStore = old?.priceFromStore ?: false,
                    nutritionFromStore = old?.nutritionFromStore ?: false
                )
                item.copy(supermarketStoreLinks = item.supermarketStoreLinks + (supermarketId to link))
            }
        }
    }

    override suspend fun setStorePrice(id: Long, supermarketId: Long, price: ItemPrice) = replace(id) { item ->
        if (supermarketId !in item.supermarketIds) item
        else item.withPrice(supermarketId, price).withStoreFlags(supermarketId) { it.copy(priceFromStore = true) }
    }

    override suspend fun setStoreNutrition(id: Long, supermarketId: Long, product: NutritionProduct) = replace(id) { item ->
        if (supermarketId !in item.supermarketIds) item
        else item.withNutrition(supermarketId, product).withStoreFlags(supermarketId) { it.copy(nutritionFromStore = true) }
    }

    private fun Item.withNutrition(supermarketId: Long, product: NutritionProduct?) = copy(
        supermarketNutrition = if (product == null) supermarketNutrition - supermarketId else supermarketNutrition + (supermarketId to product)
    )

    private fun Item.withPrice(supermarketId: Long, price: ItemPrice?) = copy(
        supermarketPrices = if (price == null) supermarketPrices - supermarketId else supermarketPrices + (supermarketId to price)
    )

    private fun Item.withStoreFlags(supermarketId: Long, change: (StoreLink) -> StoreLink): Item {
        val link = supermarketStoreLinks[supermarketId] ?: return this
        return copy(supermarketStoreLinks = supermarketStoreLinks + (supermarketId to change(link)))
    }

    override suspend fun deleteItem(id: Long) {
        items.removeAll { it.id == id }
        lists.values.forEach { it.remove(id) }
        changed()
    }

    override fun getShoppingItems(listId: Long): Flow<List<ShoppingItem>> = observe {
        lists[listId].orEmpty().map { (itemId, entry) -> shoppingItem(listId, itemId, entry) }
    }

    override fun getAllShoppingItems(): Flow<List<ShoppingItem>> = observe {
        lists.flatMap { (listId, list) -> list.map { (itemId, entry) -> shoppingItem(listId, itemId, entry) } }
    }

    override suspend fun getCheckedStates(listId: Long): Map<Long, Boolean> =
        lists[listId].orEmpty().mapValues { it.value.isChecked }

    override suspend fun addItemsToList(listId: Long, quantities: Map<Long, Int>) {
        val list = lists.getOrPut(listId) { mutableMapOf() }
        quantities.forEach { (itemId, quantity) -> if (itemId !in list) list[itemId] = ListEntry(quantity) }
        changed()
    }

    override suspend fun updateShoppingItem(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        updateItemDetails(itemId, name, unit, categoryId)
        lists.getValue(listId)[itemId] = lists.getValue(listId).getValue(itemId).copy(quantity = quantity)
        changed()
    }

    override suspend fun setShoppingItemChecked(listId: Long, itemId: Long, isChecked: Boolean) {
        val list = lists[listId] ?: return
        list[itemId]?.let { list[itemId] = it.copy(isChecked = isChecked) }
        changed()
    }

    override suspend fun setAllShoppingItemsChecked(listId: Long, isChecked: Boolean) {
        lists[listId]?.entries?.forEach { it.setValue(it.value.copy(isChecked = isChecked)) }
        changed()
    }

    override suspend fun setUnboughtInAllLists(itemIds: Collection<Long>) {
        lists.values.forEach { list ->
            itemIds.forEach { itemId -> list[itemId]?.let { list[itemId] = it.copy(isChecked = false) } }
        }
        changed()
    }

    override suspend fun removeShoppingItem(listId: Long, itemId: Long) {
        lists[listId]?.remove(itemId)
        changed()
    }
}
