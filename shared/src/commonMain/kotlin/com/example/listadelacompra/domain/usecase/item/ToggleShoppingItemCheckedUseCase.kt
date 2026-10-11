package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlin.time.Clock

/**
 * Marks an item of a list as bought or not. Becoming bought records a purchase of it, which the
 * reminders are computed from; unmarking it keeps the records.
 */
class ToggleShoppingItemCheckedUseCase(
    private val shoppingItemRepository: ShoppingItemRepository,
    private val itemRepository: ItemRepository,
    private val transaction: TransactionRunner,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    suspend operator fun invoke(listId: Long, itemId: Long, isChecked: Boolean) = transaction.run {
        // Only a change from not bought counts, so marking it twice doesn't record two purchases.
        if (isChecked && shoppingItemRepository.getCheckedStates(listId)[itemId] == false) {
            itemRepository.addPurchase(itemId, listId, now())
        }
        shoppingItemRepository.setShoppingItemChecked(listId, itemId, isChecked)
    }
}
