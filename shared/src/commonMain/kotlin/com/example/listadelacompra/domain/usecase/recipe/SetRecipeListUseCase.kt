package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.repository.RecipeRepository

/** Makes [listId] the shopping list of the recipe [recipeId]; other recipes keep theirs. */
class SetRecipeListUseCase(
    private val repository: RecipeRepository
) {
    suspend operator fun invoke(recipeId: Long, listId: Long) = repository.setRecipeList(recipeId, listId)
}
