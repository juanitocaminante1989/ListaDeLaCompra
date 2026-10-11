package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.repository.SettingsRepository

class SetReferenceListIdUseCase(
    private val repository: SettingsRepository
) {
    suspend operator fun invoke(id: Long) = repository.setReferenceListId(id)
}
