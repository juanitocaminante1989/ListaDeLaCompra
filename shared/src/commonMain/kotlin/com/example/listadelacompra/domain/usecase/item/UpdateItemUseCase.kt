package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.repository.ItemRepository

/** Changes an item's own fields and puts it in exactly the given lists and supermarkets. */
class UpdateItemUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(id: Long, name: String, unit: ItemUnit, categoryId: Long?, listIds: Set<Long>, supermarketIds: Set<Long>) =
        repository.updateItem(id, name.trim(), unit, categoryId, listIds, supermarketIds)
}
