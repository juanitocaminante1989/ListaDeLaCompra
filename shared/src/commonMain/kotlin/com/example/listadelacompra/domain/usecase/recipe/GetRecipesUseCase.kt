package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.Flow

/** Every recipe with its ingredients, sorted by name. */
class GetRecipesUseCase(
    private val repository: RecipeRepository
) {
    operator fun invoke(): Flow<List<Recipe>> = repository.getRecipes()
}
