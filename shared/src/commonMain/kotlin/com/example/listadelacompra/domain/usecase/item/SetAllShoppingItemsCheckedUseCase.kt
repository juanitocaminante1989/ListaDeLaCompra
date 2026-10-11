package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlin.time.Clock

/**
 * Like [ToggleShoppingItemCheckedUseCase] for every item of the list: marking them as bought
 * records a purchase only of those that weren't bought yet.
 */
class SetAllShoppingItemsCheckedUseCase(
    private val shoppingItemRepository: ShoppingItemRepository,
    private val itemRepository: ItemRepository,
    private val transaction: TransactionRunner,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
    suspend operator fun invoke(listId: Long, isChecked: Boolean) = transaction.run {
        if (isChecked) {
            val purchasedAt = now()
            shoppingItemRepository.getCheckedStates(listId)
                .filterValues { checked -> !checked }
                .keys
                .forEach { itemId -> itemRepository.addPurchase(itemId, listId, purchasedAt) }
        }
        shoppingItemRepository.setAllShoppingItemsChecked(listId, isChecked)
    }
}
