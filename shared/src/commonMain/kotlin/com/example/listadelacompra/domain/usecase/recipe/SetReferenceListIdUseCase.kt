package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.repository.RecipeSettingsRepository

class SetReferenceListIdUseCase(
    private val repository: RecipeSettingsRepository
) {
    suspend operator fun invoke(id: Long) = repository.setReferenceListId(id)
}
