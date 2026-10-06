package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow

class GetItemPurchasesUseCase(
    private val repository: ItemRepository
) {
    operator fun invoke(itemId: Long): Flow<List<Purchase>> = repository.getPurchases(itemId)
}
