package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ShoppingItemRepository

class UpdateShoppingItemUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(id: Long, name: String, quantity: Int, unit: ItemUnit, categoryId: Long?) =
        repository.updateShoppingItem(id, name.trim(), quantity, unit, categoryId)
}
