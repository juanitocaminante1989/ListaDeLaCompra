package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class SetAllShoppingItemsCheckedUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, isChecked: Boolean) =
        repository.setAllShoppingItemsChecked(listId, isChecked)
}
