package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.item.withSharedBoughtState
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.repository.ShoppingItemRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The items of a list; one bought in another list comes bought, see [withSharedBoughtState]. */
class GetShoppingItemsUseCase(
    private val repository: ShoppingItemRepository
) {
    operator fun invoke(listId: Long): Flow<List<ShoppingItem>> =
        combine(repository.getShoppingItems(listId), repository.getAllShoppingItems()) { items, all ->
            items.withSharedBoughtState(all)
        }
}
