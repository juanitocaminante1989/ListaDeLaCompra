package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ItemRepository

/** Deletes an item, taking it out of every list, supermarket and recipe. */
class DeleteItemUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteItem(id)
}
