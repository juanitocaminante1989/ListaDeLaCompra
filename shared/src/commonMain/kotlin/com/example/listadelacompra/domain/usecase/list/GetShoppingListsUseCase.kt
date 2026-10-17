package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.repository.ShoppingListRepository
import kotlinx.coroutines.flow.Flow

/** The shopping lists, the newest first. */
class GetShoppingListsUseCase(
    private val repository: ShoppingListRepository
) {
    operator fun invoke(): Flow<List<ShoppingList>> = repository.getShoppingLists()
}
