package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import kotlinx.coroutines.flow.Flow

class GetShoppingItemsUseCase(
    private val repository: ShoppingItemRepository
) {
    operator fun invoke(listId: Long): Flow<List<ShoppingItem>> =
        repository.getShoppingItems(listId)
}
