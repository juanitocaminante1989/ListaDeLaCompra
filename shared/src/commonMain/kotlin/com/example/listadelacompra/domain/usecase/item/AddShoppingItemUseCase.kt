package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import com.example.listadelacompra.domain.repository.TransactionRunner

/**
 * Adds an item to a list. [itemId] is the existing item the user picked; without it, an existing
 * item with the same name that isn't in the list yet is reused, so typing the name instead of
 * picking the suggestion doesn't create a duplicate. Otherwise a new item is created. Either way
 * the item takes the given name, unit and category; one already in the list keeps its quantity.
 */
class AddShoppingItemUseCase(
    private val itemRepository: ItemRepository,
    private val shoppingItemRepository: ShoppingItemRepository,
    private val transaction: TransactionRunner
) {
    suspend operator fun invoke(listId: Long, itemId: Long?, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) {
        val trimmedName = name.trim()
        transaction.run {
            val existingId = itemId ?: run {
                val inList = shoppingItemRepository.getCheckedStates(listId).keys
                itemRepository.findItemIdsByName(trimmedName).firstOrNull { it !in inList }
            }
            val id = if (existingId != null) {
                itemRepository.updateItemDetails(existingId, trimmedName, unit, categoryId)
                existingId
            } else {
                itemRepository.createItem(trimmedName, unit, categoryId, listIds = emptySet(), supermarketIds = emptySet())
            }
            shoppingItemRepository.addItemsToList(listId, mapOf(id to quantity))
        }
    }
}
