package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class AddShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, name: String, quantity: Int) =
        repository.addShoppingItem(listId, name.trim(), quantity)
}
