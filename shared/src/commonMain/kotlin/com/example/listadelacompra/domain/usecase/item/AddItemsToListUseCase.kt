package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ShoppingItemRepository

/** Adds ingredients to a list: each item id of [quantities] with its quantity. */
class AddItemsToListUseCase(
    private val repository: ShoppingItemRepository
) {
    suspend operator fun invoke(listId: Long, quantities: Map<Long, Int>) {
        val valid = quantities.filterValues { it > 0 }
        if (valid.isNotEmpty()) repository.addItemsToList(listId, valid)
    }
}
