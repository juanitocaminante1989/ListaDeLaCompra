package com.example.listadelacompra.data.ai

import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.recipe.RecipeInterpretationException
import com.example.listadelacompra.domain.recipe.RecipeInterpreter
import com.llamatik.core.platform.LlamaBridge
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Reads recipes with the selected downloaded model through llama.cpp (Llamatik), on the phone:
 * the text never leaves it. The model is loaded the first time it is needed and stays in memory
 * until [release] or until another model is selected. The answer is held to [RecipePrompt.SCHEMA] while it is generated.
 */
class LlamaRecipeInterpreter(
    private val store: DownloadedRecipeModelStore
) : RecipeInterpreter {

    /** llama.cpp keeps one model and one generation at a time, so every call goes through one thread. */
    private val engine = Dispatchers.IO.limitedParallelism(1)

    /** The model file loaded now, null when none is. Only touched on [engine]. */
    private var loadedPath: String? = null

    override suspend fun interpret(text: String): RecipeDraft = coroutineScope {
        val generation = async(engine) { generate(text) }
        try {
            generation.await()
        } catch (e: CancellationException) {
            // The native call doesn't see coroutine cancellation: stop it so the thread is freed.
            LlamaBridge.nativeCancelGenerate()
            throw e
        }
    }

    override suspend fun release() = withContext(engine) {
        if (loadedPath != null) {
            LlamaBridge.shutdown()
            loadedPath = null
        }
    }

    private fun generate(text: String): RecipeDraft {
        val path = store.modelPath ?: throw RecipeInterpretationException("The recipe model isn't downloaded")
        if (loadedPath != path) {
            // Another model was selected: free the one in memory first, two don't fit.
            if (loadedPath != null) {
                LlamaBridge.shutdown()
                loadedPath = null
            }
            load(path)
        }
        val answer = try {
            LlamaBridge.generateJsonWithContext(
                systemPrompt = RecipePrompt.SYSTEM,
                contextBlock = "",
                userPrompt = text,
                jsonSchema = RecipePrompt.SCHEMA
            )
        } catch (e: Exception) {
            throw RecipeInterpretationException("The recipe model failed", e)
        }
        return parseRecipeDraft(answer)
    }

    /** Loads the model at [path] with settings for short, faithful answers. */
    private fun load(path: String) {
        LlamaBridge.updateGenerateParams(
            temperature = 0.1f,
            maxTokens = 1024,
            topP = 0.9f,
            topK = 40,
            repeatPenalty = 1.05f,
            contextLength = 4096,
            numThreads = 4,
            useMmap = true,
            flashAttention = false,
            batchSize = 512,
            gpuLayers = 0
        )
        if (!LlamaBridge.initGenerateModel(path)) {
            throw RecipeInterpretationException("The recipe model couldn't be loaded")
        }
        loadedPath = path
    }
}
