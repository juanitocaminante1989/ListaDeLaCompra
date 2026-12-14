package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.recipe.RecipeModelStore

/**
 * Chooses which model reads recipes from now on. It isn't saved: when the app opens again, the
 * store picks a downloaded model that fits the phone, or the default one.
 */
class SelectRecipeModelUseCase(private val store: RecipeModelStore) {
    operator fun invoke(modelId: String) = store.select(modelId)
}
