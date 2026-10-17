package com.example.listadelacompra.domain.repository

import kotlinx.coroutines.flow.Flow

/** Settings about recipes and the diet. */
interface RecipeSettingsRepository {
    /**
     * The list the ingredients of recipes and of the diet are compared with, to know what is
     * missing; null if the user never chose one. It may point to a list that no longer exists.
     */
    fun getReferenceListId(): Flow<Long?>
    suspend fun setReferenceListId(id: Long)
}
