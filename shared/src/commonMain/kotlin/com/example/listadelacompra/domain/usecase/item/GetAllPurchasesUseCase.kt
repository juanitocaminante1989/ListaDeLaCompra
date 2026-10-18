package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.model.Purchase
import com.example.listadelacompra.domain.repository.ItemRepository
import kotlinx.coroutines.flow.Flow

/** Every time any item was bought, the most recent first. */
class GetAllPurchasesUseCase(
    private val repository: ItemRepository
) {
    operator fun invoke(): Flow<List<Purchase>> = repository.observeAllPurchases()
}
