package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.repository.ShoppingListRepository

/** Renames a shopping list. */
class RenameShoppingListUseCase(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(id: Long, name: String) =
        repository.renameShoppingList(id, name.trim())
}
