package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ItemRepository

/** Deletes every record of when an item was bought. */
class DeleteItemPurchasesUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(itemId: Long) = repository.deletePurchasesOfItem(itemId)
}
