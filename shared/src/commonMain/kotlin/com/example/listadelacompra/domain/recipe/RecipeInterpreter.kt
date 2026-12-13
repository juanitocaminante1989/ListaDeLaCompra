package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.RecipeDraft

/**
 * Reads a recipe out of free text, as the user would write or paste it. It runs on the phone, so
 * it needs [RecipeModelStore]'s model downloaded first.
 */
interface RecipeInterpreter {
    /**
     * The recipe [text] describes, leaving empty what it doesn't say. Slow (seconds): call it off
     * the main thread; cancelling the caller stops the model.
     *
     * @throws RecipeInterpretationException when the model is missing, can't be loaded or answers
     * something that isn't a recipe.
     */
    suspend fun interpret(text: String): RecipeDraft

    /** Frees the memory the model takes, e.g. before its file is deleted. Loaded again when needed. */
    suspend fun release()
}

/** Why a text couldn't be read as a recipe. */
class RecipeInterpretationException(message: String, cause: Throwable? = null) : Exception(message, cause)
