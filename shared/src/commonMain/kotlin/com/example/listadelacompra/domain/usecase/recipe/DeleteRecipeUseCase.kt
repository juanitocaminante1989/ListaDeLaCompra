package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.repository.RecipeRepository

class DeleteRecipeUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteRecipe(id)
}
