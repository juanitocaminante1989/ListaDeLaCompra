package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.repository.RecipeSettingsRepository
import kotlinx.coroutines.flow.Flow

/** The id of the list ingredients are compared with, as chosen by the user; see [com.example.listadelacompra.domain.recipe.referenceList]. */
class GetReferenceListIdUseCase(
    private val repository: RecipeSettingsRepository
) {
    operator fun invoke(): Flow<Long?> = repository.getReferenceListId()
}
