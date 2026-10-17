package com.example.listadelacompra.domain.usecase.supermarket

import com.example.listadelacompra.domain.repository.SupermarketRepository

/** Deletes a supermarket; its items are kept. */
class DeleteSupermarketUseCase(
    private val repository: SupermarketRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteSupermarket(id)
}
