package com.example.listadelacompra.domain.usecase.supermarket

import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.domain.repository.SupermarketRepository
import kotlinx.coroutines.flow.Flow

class GetSupermarketsUseCase(
    private val repository: SupermarketRepository
) {
    operator fun invoke(): Flow<List<Supermarket>> = repository.getSupermarkets()
}
