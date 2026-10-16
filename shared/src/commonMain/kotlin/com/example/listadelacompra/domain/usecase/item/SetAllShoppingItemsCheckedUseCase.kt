package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.item.boughtItemIds
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * Like [ToggleShoppingItemCheckedUseCase] for every item of the list: marking them as bought
 * records a purchase only of those that weren't bought yet in any list, and unmarking them unmarks
 * them in every list.
 */
class SetAllShoppingItemsCheckedUseCase(
    private val shoppingItemRepository: ShoppingItemRepository,
    private val itemRepository: ItemRepository,
    private val transaction: TransactionRunner,
    private val clock: Clock
) {
    suspend operator fun invoke(listId: Long, isChecked: Boolean) = transaction.run {
        val itemIds = shoppingItemRepository.getCheckedStates(listId).keys
        if (!isChecked) {
            shoppingItemRepository.setUnboughtInAllLists(itemIds)
            return@run
        }
        val purchasedAt = clock.now().toEpochMilliseconds()
        val bought = shoppingItemRepository.getAllShoppingItems().first().boughtItemIds()
        (itemIds - bought).forEach { itemId -> itemRepository.addPurchase(itemId, listId, purchasedAt) }
        shoppingItemRepository.setAllShoppingItemsChecked(listId, true)
    }
}
