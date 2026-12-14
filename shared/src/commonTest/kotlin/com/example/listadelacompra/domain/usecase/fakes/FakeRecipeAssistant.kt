package com.example.listadelacompra.domain.usecase.fakes

import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.recipe.RecipeInterpreter
import com.example.listadelacompra.domain.recipe.RecipeModelOption
import com.example.listadelacompra.domain.recipe.RecipeModelState
import com.example.listadelacompra.domain.recipe.RecipeModelStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Answers each [interpret] with the next of [drafts] (the last one again when they run out),
 * remembering the texts it was given. With [gate] set it waits for it first, to see the reading
 * step; [failure] makes it fail instead.
 */
class FakeRecipeInterpreter(vararg drafts: RecipeDraft) : RecipeInterpreter {
    private val drafts = drafts.toList()
    val texts = mutableListOf<String>()
    var gate: CompletableDeferred<Unit>? = null
    var failure: Exception? = null
    var released = false

    override suspend fun interpret(text: String): RecipeDraft {
        texts += text
        gate?.await()
        failure?.let { throw it }
        return drafts[minOf(texts.size - 1, drafts.lastIndex)]
    }

    override suspend fun release() {
        released = true
    }
}

/** A model store whose state tests set by hand, counting what was asked of it; it offers [models]. */
class FakeRecipeModelStore(
    initial: RecipeModelState = RecipeModelState.Ready(1_000),
    models: List<RecipeModelOption> = listOf(
        RecipeModelOption("small", "Small", 1_000, 0, fitsDevice = true, isDownloaded = true),
        RecipeModelOption("big", "Big", 2_000, 0, fitsDevice = true, isDownloaded = false)
    )
) : RecipeModelStore {
    override val state = MutableStateFlow(initial)
    override val models = MutableStateFlow(models)
    override val selectedModelId = MutableStateFlow(models.first().id)

    override fun select(modelId: String) {
        selectedModelId.value = modelId
    }
    var downloads = 0
    var cancels = 0
    var deletes = 0

    override fun startDownload() {
        downloads++
    }

    override fun cancelDownload() {
        cancels++
    }

    override suspend fun delete() {
        deletes++
        state.value = RecipeModelState.NotDownloaded(1_000)
    }
}
