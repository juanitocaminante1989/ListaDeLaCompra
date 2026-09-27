package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ShoppingItemRepository

/** Takes an item out of a list without deleting the item. */
class RemoveShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, itemId: Long) = repository.removeShoppingItem(listId, itemId)
}
