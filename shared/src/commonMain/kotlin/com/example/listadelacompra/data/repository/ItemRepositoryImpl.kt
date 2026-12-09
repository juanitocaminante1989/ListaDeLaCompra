package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.mapper.toColumns
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.data.mapper.toStoreLink
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

/** Items and their purchases over [ShoppingItemDao]; new items are stamped with the injected clock. */
class ItemRepositoryImpl(
    private val dao: ShoppingItemDao,
    private val clock: Clock
) : ItemRepository {

    override fun getItems(): Flow<List<Item>> =
        combine(dao.getItems(), dao.getListItems(), dao.getSupermarketItems()) { items, listItems, supermarketItems ->
            val listIdsByItem = listItems.groupBy({ it.itemId }, { it.listId })
            val supermarketItemsByItem = supermarketItems.groupBy { it.itemId }
            items.map { item ->
                val inSupermarkets = supermarketItemsByItem[item.id].orEmpty()
                item.toDomain(
                    listIds = listIdsByItem[item.id].orEmpty().toSet(),
                    supermarketIds = inSupermarkets.map { it.supermarketId }.toSet(),
                    supermarketNutrition = inSupermarkets
                        .mapNotNull { link -> link.nutrition?.toDomain()?.let { link.supermarketId to it } }
                        .toMap(),
                    supermarketPrices = inSupermarkets
                        .mapNotNull { link -> link.price?.toDomain()?.let { link.supermarketId to it } }
                        .toMap(),
                    supermarketStoreLinks = inSupermarkets
                        .mapNotNull { link -> link.toStoreLink()?.let { link.supermarketId to it } }
                        .toMap()
                )
            }
        }

    override suspend fun findItemIdsByName(name: String): List<Long> =
        dao.findIdsByName(name)

    override fun getPurchases(itemId: Long): Flow<List<Purchase>> =
        dao.getPurchases(itemId).map { purchases -> purchases.map { it.toDomain() } }

    override suspend fun getAllPurchases(): List<Purchase> =
        dao.getAllPurchases().map { it.toDomain() }

    override fun observeAllPurchases(): Flow<List<Purchase>> =
        dao.observeAllPurchases().map { purchases -> purchases.map { it.toDomain() } }

    override suspend fun addPurchase(itemId: Long, listId: Long, purchasedAt: Long) =
        dao.insertPurchase(PurchaseEntity(itemId = itemId, listId = listId, purchasedAt = purchasedAt))

    override suspend fun deletePurchase(id: Long) =
        dao.deletePurchase(id)

    override suspend fun deletePurchasesOfItem(itemId: Long) =
        dao.deletePurchasesOfItem(itemId)

    override suspend fun createItem(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) =
        dao.createItem(name, unit, categoryId, listIds, supermarketIds, clock.now().toEpochMilliseconds())

    override suspend fun updateItem(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) =
        dao.updateItemAndLists(id, name, unit, categoryId, listIds, supermarketIds)

    override suspend fun updateItemDetails(id: Long, name: String, unit: ItemUnit, categoryId: Long?) =
        dao.updateItem(id, name, unit, categoryId)

    override suspend fun setItemUnit(id: Long, unit: ItemUnit) =
        dao.updateItemUnit(id, unit)

    override suspend fun setItemNutrition(id: Long, supermarketId: Long?, product: NutritionProduct?) =
        dao.updateNutrition(id, supermarketId, product?.toColumns())

    override suspend fun setItemPrice(id: Long, supermarketId: Long, price: ItemPrice?) {
        val columns = price?.toColumns()
        dao.updatePrice(id, supermarketId, columns?.price, columns?.priceGrams, columns?.priceDate, fromStore = false)
    }

    override suspend fun setStoreLink(id: Long, supermarketId: Long, product: StoreProduct?) =
        dao.updateStoreLink(id, supermarketId, product?.chain, product?.id, product?.name)

    override suspend fun setStorePrice(id: Long, supermarketId: Long, price: ItemPrice) {
        val columns = price.toColumns()
        dao.updatePrice(id, supermarketId, columns.price, columns.priceGrams, columns.priceDate, fromStore = true)
    }

    override suspend fun setStoreNutrition(id: Long, supermarketId: Long, product: NutritionProduct) =
        dao.updateNutrition(id, supermarketId, product.toColumns(), fromStore = true)

    override suspend fun deleteItem(id: Long) =
        dao.deleteItem(id)
}
