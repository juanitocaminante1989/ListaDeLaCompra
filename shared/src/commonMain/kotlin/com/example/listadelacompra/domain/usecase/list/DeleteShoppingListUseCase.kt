package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.repository.ShoppingListRepository

/** Deletes a list; its items are kept. */
class DeleteShoppingListUseCase(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteShoppingList(id)
}
