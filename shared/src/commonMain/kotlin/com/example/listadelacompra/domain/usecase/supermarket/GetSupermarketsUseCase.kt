package com.example.listadelacompra.domain.usecase.supermarket

import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.repository.SupermarketRepository
import kotlinx.coroutines.flow.Flow

/** Every supermarket with its items, sorted by name. */
class GetSupermarketsUseCase(
    private val repository: SupermarketRepository
) {
    operator fun invoke(): Flow<List<Supermarket>> = repository.getSupermarkets()
}
