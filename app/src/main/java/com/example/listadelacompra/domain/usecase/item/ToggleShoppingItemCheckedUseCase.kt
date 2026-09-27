package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class ToggleShoppingItemCheckedUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, itemId: Long, isChecked: Boolean) =
        repository.setShoppingItemChecked(listId, itemId, isChecked)
}
