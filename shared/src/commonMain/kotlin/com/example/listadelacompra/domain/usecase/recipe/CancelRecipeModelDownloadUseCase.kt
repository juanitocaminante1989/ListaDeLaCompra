package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.recipe.RecipeModelStore

/** Stops downloading the recipe model and throws the partial file away. */
class CancelRecipeModelDownloadUseCase(private val store: RecipeModelStore) {
    operator fun invoke() = store.cancelDownload()
}
