package com.example.listadelacompra.domain.usecase.item

import com.example.listadelacompra.domain.repository.ItemRepository

class DeletePurchaseUseCase(
    private val repository: ItemRepository
) {
    suspend operator fun invoke(id: Long) = repository.deletePurchase(id)
}
