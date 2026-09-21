package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.repository.ShoppingListRepository

class CreateShoppingListUseCase(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(name: String): Long =
        repository.createShoppingList(name.trim())
}
