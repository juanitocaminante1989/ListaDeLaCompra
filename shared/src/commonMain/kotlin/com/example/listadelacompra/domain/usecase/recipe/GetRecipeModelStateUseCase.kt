package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.recipe.RecipeModelState
import com.example.listadelacompra.domain.recipe.RecipeModelStore
import kotlinx.coroutines.flow.StateFlow

/** Whether the recipe model is on the phone, being downloaded or missing. */
class GetRecipeModelStateUseCase(private val store: RecipeModelStore) {
    operator fun invoke(): StateFlow<RecipeModelState> = store.state
}
