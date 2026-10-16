package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.item.withSharedBoughtState
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Every item of every list (an item in two lists appears twice); one bought in any list comes
 * bought in all of them, see [withSharedBoughtState].
 */
class GetAllShoppingItemsUseCase(
    private val repository: ShoppingItemRepository
) {
    operator fun invoke(): Flow<List<ShoppingItem>> =
        repository.getAllShoppingItems().map { it.withSharedBoughtState(it) }
}
