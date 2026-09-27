package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class AddShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    /** [itemId] is the existing item to add, or null to add one by name. */
    suspend operator fun invoke(listId: Long, itemId: Long?, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) =
        repository.addShoppingItem(listId, itemId, name.trim(), quantity, unit, categoryId)
}
