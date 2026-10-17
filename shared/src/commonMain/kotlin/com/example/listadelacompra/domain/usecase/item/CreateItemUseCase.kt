package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ItemRepository

/** Creates an item (name trimmed) in each of the given lists and supermarkets. Returns its id. */
class CreateItemUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) =
        repository.createItem(name.trim(), unit, categoryId, listIds, supermarketIds)
}
