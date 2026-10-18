package com.example.listadelacompra.domain.usecase.nutrition

import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.NutritionRepository
import kotlinx.coroutines.flow.first
import kotlin.coroutines.cancellation.CancellationException

/**
 * Links the item [itemId] to the chosen Open Food Facts [product]: in general when [supermarketId]
 * is null, or in that supermarket, which must be one where the item is sold (a supermarket on its
 * own has no nutrition values). The values are read again from the product's own page, which is
 * more complete than a search result; if that fails, those of [product] are kept. Once linked,
 * they are read from the database, without network.
 */
class LinkItemNutritionUseCase(
    private val items: ItemRepository,
    private val nutrition: NutritionRepository
) {
    suspend operator fun invoke(itemId: Long, supermarketId: Long?, product: NutritionProduct) {
        if (supermarketId != null) {
            val item = items.getItems().first().firstOrNull { it.id == itemId } ?: return
            if (supermarketId !in item.supermarketIds) return
        }
        val current = try {
            nutrition.getProduct(product.code)?.takeUnless { it.nutrition.isEmpty }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The search result is already good enough to link; the network may have just dropped.
            null
        }
        items.setItemNutrition(itemId, supermarketId, current ?: product)
    }
}
