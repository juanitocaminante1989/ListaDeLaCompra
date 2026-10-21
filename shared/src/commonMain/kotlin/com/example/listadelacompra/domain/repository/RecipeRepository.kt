package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

/** Recipes and the items they need. */
interface RecipeRepository {
    /** Every recipe with its ingredients, sorted by name. */
    fun getRecipes(): Flow<List<Recipe>>
    /**
     * Creates the recipe ([id] 0) or updates it, making it need exactly [ingredients] (item id to
     * quantity, for [servings] people). Returns the recipe id.
     */
    suspend fun saveRecipe(id: Long, name: String, instructions: String, prepMinutes: Int?, servings: Int, ingredients: Map<Long, Int>): Long
    /** Makes [listId] the shopping list of the recipe [recipeId], replacing the one it had. */
    suspend fun setRecipeList(recipeId: Long, listId: Long)
    /** Deletes the recipe and takes it out of the diet; its items are kept. */
    suspend fun deleteRecipe(id: Long)
}
