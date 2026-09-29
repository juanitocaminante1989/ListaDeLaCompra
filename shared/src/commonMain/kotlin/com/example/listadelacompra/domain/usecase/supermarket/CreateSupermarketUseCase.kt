package com.example.listadelacompra.domain.usecase.supermarket

import com.example.listadelacompra.domain.repository.SupermarketRepository

class CreateSupermarketUseCase(
    private val repository: SupermarketRepository
) {
    suspend operator fun invoke(name: String, itemIds: Set<Long>): Long =
        repository.createSupermarket(name.trim(), itemIds)
}
