package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredientInput
import kotlinx.coroutines.flow.Flow

interface RecipeRepository {
    /** Every recipe with its ingredients, sorted by name. */
    fun getRecipes(): Flow<List<Recipe>>
    /**
     * Creates the recipe ([id] 0) or updates it, creating the items of [ingredients] that don't
     * exist yet. Returns the recipe id.
     */
    suspend fun saveRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?, ingredients: List<RecipeIngredientInput>): Long
    /** Deletes the recipe and takes it out of the diet; its items are kept. */
    suspend fun deleteRecipe(id: Long)
}
