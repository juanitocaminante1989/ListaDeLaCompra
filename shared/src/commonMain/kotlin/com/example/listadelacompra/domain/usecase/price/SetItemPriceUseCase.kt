package com.example.listadelacompra.domain.usecase.price

import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * Sets what the item [itemId] costs in the supermarket [supermarketId], which must be one where it
 * is sold; null removes the price. A price that isn't above zero is ignored, and so is a size that
 * isn't, keeping the price as one per unit.
 */
class SetItemPriceUseCase(
    private val items: ItemRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(itemId: Long, supermarketId: Long, price: ItemPrice?) {
        val item = items.getItems().first().firstOrNull { it.id == itemId } ?: return
        if (supermarketId !in item.supermarketIds) return
        if (price != null && !price.amount.isPositive()) return
        items.setItemPrice(itemId, supermarketId, price?.copy(grams = price.grams?.takeIf { it.isPositive() }))
    }

    /** Sets a price the user typed: [amount] euros for [grams] (null when per unit), as of today. */
    suspend fun typed(itemId: Long, supermarketId: Long, amount: Double, grams: Double?) =
        invoke(itemId, supermarketId, ItemPrice(amount, grams, clock.today()))

    private fun Double.isPositive() = this > 0 && isFinite()
}
