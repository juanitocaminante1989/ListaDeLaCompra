package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import kotlinx.coroutines.flow.Flow

class GetAllShoppingItemsUseCase(
    private val repository: ShoppingItemRepository
) {
    operator fun invoke(): Flow<List<ShoppingItem>> = repository.getAllShoppingItems()
}
