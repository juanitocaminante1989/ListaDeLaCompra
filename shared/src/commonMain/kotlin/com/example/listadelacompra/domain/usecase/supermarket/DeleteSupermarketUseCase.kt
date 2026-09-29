package com.example.listadelacompra.domain.usecase.supermarket

import com.example.listadelacompra.domain.repository.SupermarketRepository

class DeleteSupermarketUseCase(
    private val repository: SupermarketRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteSupermarket(id)
}
