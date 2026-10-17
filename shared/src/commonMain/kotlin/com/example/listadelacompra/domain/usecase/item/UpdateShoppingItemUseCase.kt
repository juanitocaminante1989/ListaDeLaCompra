package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ShoppingItemRepository

/**
 * Changes an item of a list: its name, unit and category (shared by every list it is in) and its
 * quantity in this list.
 */
class UpdateShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, itemId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) =
        repository.updateShoppingItem(listId, itemId, name.trim(), quantity, unit, categoryId)
}
