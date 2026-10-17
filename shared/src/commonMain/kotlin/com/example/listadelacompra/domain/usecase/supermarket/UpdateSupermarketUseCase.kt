package com.example.listadelacompra.domain.usecase.supermarket

import com.example.listadelacompra.domain.repository.SupermarketRepository

/** Renames a supermarket and makes it have exactly the given items. */
class UpdateSupermarketUseCase(
    private val repository: SupermarketRepository
) {
    suspend operator fun invoke(id: Long, name: String, itemIds: Set<Long>) =
        repository.updateSupermarket(id, name.trim(), itemIds)
}
