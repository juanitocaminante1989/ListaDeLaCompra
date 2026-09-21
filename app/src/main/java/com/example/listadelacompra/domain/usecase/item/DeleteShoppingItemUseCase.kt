package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class DeleteShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteShoppingItem(id)
}
