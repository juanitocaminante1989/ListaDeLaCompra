package com.example.listadelacompra.domain.usecase.store

import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.StoreCatalogRepository
import kotlinx.coroutines.flow.first
import kotlin.coroutines.cancellation.CancellationException

/**
 * Brings up to date the prices and nutrition values of the items [itemIds] in every supermarket
 * where they are linked to an EasyCompra product, from the last copy of its catalog: only those
 * that came from it, never what the user set by hand, and only what changed. A product that is no
 * longer in the catalog, or a catalog that can't be read (no connection), leaves what was saved.
 * Run when an item's or a recipe's detail is opened.
 */
class RefreshStoreProductsUseCase(
    private val items: ItemRepository,
    private val catalog: StoreCatalogRepository
) {
    suspend operator fun invoke(itemIds: Collection<Long>) {
        val wanted = itemIds.toSet()
        val linked = items.getItems().first()
            .filter { it.id in wanted }
            .flatMap { item -> item.supermarketStoreLinks.map { (supermarketId, link) -> Triple(item, supermarketId, link) } }
            .filter { (_, _, link) -> link.priceFromStore || link.nutritionFromStore }
        if (linked.isEmpty()) return

        linked.groupBy { (_, _, link) -> link.chain }.forEach { (chain, links) ->
            val products = try {
                catalog.products(chain).associateBy { it.id }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Without the catalog, what was saved is still the best known; try again next time.
                return@forEach
            }
            links.forEach { (item, supermarketId, link) ->
                val product = products[link.productId] ?: return@forEach
                val price = product.price
                if (link.priceFromStore && price != null && price != item.supermarketPrices[supermarketId]) {
                    items.setStorePrice(item.id, supermarketId, price)
                }
                if (link.nutritionFromStore && !product.nutrition.isEmpty) {
                    val nutrition = product.toNutritionProduct(item.fiberIn(supermarketId, product))
                    if (nutrition != item.supermarketNutrition[supermarketId]) {
                        items.setStoreNutrition(item.id, supermarketId, nutrition)
                    }
                }
            }
        }
    }
}
