package com.example.listadelacompra.domain.usecase.recipe

import com.example.listadelacompra.domain.recipe.RecipeModelOption
import com.example.listadelacompra.domain.recipe.RecipeModelStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Every recipe model that can be chosen, with the id of the one selected now. */
class GetRecipeModelsUseCase(private val store: RecipeModelStore) {
    operator fun invoke(): Flow<Pair<List<RecipeModelOption>, String>> =
        combine(store.models, store.selectedModelId, ::Pair)
}
