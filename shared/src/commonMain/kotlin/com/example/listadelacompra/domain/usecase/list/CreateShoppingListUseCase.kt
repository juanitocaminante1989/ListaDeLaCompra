package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.repository.ShoppingListRepository

/** Creates a shopping list called `name` (trimmed). Returns its id. */
class CreateShoppingListUseCase(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(name: String): Long =
        repository.createShoppingList(name.trim())
}
