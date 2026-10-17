package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.repository.RecipeRepository

/** Deletes a recipe and takes it out of the diet; its items are kept. */
class DeleteRecipeUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteRecipe(id)
}
