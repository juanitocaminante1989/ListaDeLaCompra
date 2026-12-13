package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.recipe.RecipeInterpreter
import com.example.listadelacompra.domain.recipe.RecipeModelStore

/** Deletes the recipe model to free space: unloads it from memory first, then removes its file. */
class DeleteRecipeModelUseCase(
    private val interpreter: RecipeInterpreter,
    private val store: RecipeModelStore
) {
    suspend operator fun invoke() {
        interpreter.release()
        store.delete()
    }
}
