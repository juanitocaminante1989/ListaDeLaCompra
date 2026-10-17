package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow

/** Every time the item was bought, the most recent first. */
class GetItemPurchasesUseCase(
    private val repository: ItemRepository
) {
    operator fun invoke(itemId: Long): Flow<List<Purchase>> = repository.getPurchases(itemId)
}
