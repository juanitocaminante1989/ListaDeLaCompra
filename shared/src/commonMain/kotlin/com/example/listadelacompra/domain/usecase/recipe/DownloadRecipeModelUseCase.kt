package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.recipe.RecipeModelStore

/** Starts downloading the recipe model; it goes on while the app runs, whichever screen is open. */
class DownloadRecipeModelUseCase(private val store: RecipeModelStore) {
    operator fun invoke() = store.startDownload()
}
