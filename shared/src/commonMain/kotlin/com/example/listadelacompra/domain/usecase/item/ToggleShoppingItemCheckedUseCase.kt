package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.item.boughtItemIds
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * Marks an item of a list as bought or not. Becoming bought records a purchase of it, which the
 * reminders are computed from; unmarking it keeps the records.
 *
 * Being bought is shared by every list the item is in: one already bought in another list records
 * no new purchase, and unmarking it unmarks it in every list.
 */
class ToggleShoppingItemCheckedUseCase(
    private val shoppingItemRepository: ShoppingItemRepository,
    private val itemRepository: ItemRepository,
    private val transaction: TransactionRunner,
    private val clock: Clock
) {
    suspend operator fun invoke(listId: Long, itemId: Long, isChecked: Boolean) = transaction.run {
        if (!isChecked) {
            shoppingItemRepository.setUnboughtInAllLists(listOf(itemId))
            return@run
        }
        // Only a change from not bought counts, so marking it twice doesn't record two purchases.
        val inList = itemId in shoppingItemRepository.getCheckedStates(listId)
        val bought = itemId in shoppingItemRepository.getAllShoppingItems().first().boughtItemIds()
        if (inList && !bought) {
            itemRepository.addPurchase(itemId, listId, clock.now().toEpochMilliseconds())
        }
        shoppingItemRepository.setShoppingItemChecked(listId, itemId, true)
    }
}
