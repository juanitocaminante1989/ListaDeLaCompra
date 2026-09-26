package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class AddShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) =
        repository.addShoppingItem(listId, name.trim(), quantity, unit, categoryId)
}
