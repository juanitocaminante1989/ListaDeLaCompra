package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.repository.ItemRepository

/**
 * Puts [item] in exactly the lists [listIds]: it joins the new ones (one unit, pending) and leaves
 * the rest. Everything else about the item stays as it is.
 */
class SetItemListsUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(item: Item, listIds: Set<Long>) =
        repository.updateItem(item.id, item.name, item.unit, item.categoryId, listIds, item.supermarketIds)
}
