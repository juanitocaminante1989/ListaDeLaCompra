package com.example.listadelacompra.domain.usecase.store

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.StoreProduct
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.coroutines.flow.first

/**
 * Links the item [itemId] in the supermarket [supermarketId], which must be one where it is sold,
 * to the EasyCompra [product] the user chose, and takes from it the price there and, when the
 * chain gives them, the nutrition values (keeping the fibre the item had for the same product).
 * From then on both are refreshed from it, until the user sets either by hand.
 */
class LinkStoreProductUseCase(
    private val items: ItemRepository,
    private val transactions: TransactionRunner
) {
    suspend operator fun invoke(itemId: Long, supermarketId: Long, product: StoreProduct) {
        val item = items.getItems().first().firstOrNull { it.id == itemId } ?: return
        if (supermarketId !in item.supermarketIds) return
        transactions.run {
            items.setStoreLink(itemId, supermarketId, product)
            product.price?.let { items.setStorePrice(itemId, supermarketId, it) }
            if (!product.nutrition.isEmpty) {
                items.setStoreNutrition(itemId, supermarketId, product.toNutritionProduct(item.fiberIn(supermarketId, product)))
            }
        }
    }
}

/** The fibre the item has in the supermarket [supermarketId] when it is already [product] there. */
internal fun Item.fiberIn(supermarketId: Long, product: StoreProduct): Double? =
    supermarketNutrition[supermarketId]
        ?.takeIf { it.code == (product.barcode ?: product.id) }
        ?.nutrition?.fiber
