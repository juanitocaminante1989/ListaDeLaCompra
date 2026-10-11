package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.model.RecipeIngredientInput
import com.example.listadelacompra.domain.repository.RecipeRepository

/** Creates ([id] 0) or updates a recipe, trimming what the user typed. Returns the recipe id. */
class SaveRecipeUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(
        id: Long,
        name: String,
        instructions: String,
        prepMinutes: Int?,
        ingredients: List<RecipeIngredientInput>
    ): Long = repository.saveRecipe(
        id = id,
        name = name.trim(),
        instructions = instructions.trim(),
        prepMinutes = prepMinutes?.takeIf { it > 0 },
        ingredients = ingredients
            .map { it.copy(name = it.name.trim()) }
            .filter { it.name.isNotEmpty() && it.quantity > 0 }
    )
}
