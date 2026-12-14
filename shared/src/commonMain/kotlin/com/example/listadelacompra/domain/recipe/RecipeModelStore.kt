package com.example.listadelacompra.domain.recipe

import kotlinx.coroutines.flow.StateFlow

/**
 * The language models that can read recipes ([RecipeInterpreter]), kept on the phone. They don't
 * come with the app: each is downloaded once, on demand, and can be deleted to free space. One of
 * them is selected at a time; downloading, deleting and [state] are about that one.
 */
interface RecipeModelStore {
    /** Every model that can be chosen, with whether it is on the phone and fits it. */
    val models: StateFlow<List<RecipeModelOption>>

    /** The id of the selected model. */
    val selectedModelId: StateFlow<String>

    /** Whether the selected model is on the phone, being downloaded or not there. */
    val state: StateFlow<RecipeModelState>

    /** Selects the model [modelId] (one of [models]); ignored while a download is in progress. */
    fun select(modelId: String)

    /** Starts downloading the selected model, unless it is already there or on its way. Keeps going while the app runs. */
    fun startDownload()

    /** Stops a download in progress and throws away what came of it. */
    fun cancelDownload()

    /** Deletes the selected model from the phone (and any half download). */
    suspend fun delete()
}

/**
 * A model that can read recipes: [name] to show, how big its download is ([sizeBytes]), the
 * memory a phone needs to run it ([requiredMemoryBytes]), whether this phone has it ([fitsDevice])
 * and whether it is already downloaded.
 */
data class RecipeModelOption(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val requiredMemoryBytes: Long,
    val fitsDevice: Boolean,
    val isDownloaded: Boolean
)

/** Where the recipe model is. */
sealed interface RecipeModelState {
    /** On the phone and ready to read recipes; it takes [sizeBytes]. */
    data class Ready(val sizeBytes: Long) : RecipeModelState

    /** Not on the phone; [sizeBytes] is how much downloading it takes. */
    data class NotDownloaded(val sizeBytes: Long) : RecipeModelState

    /** Being downloaded: [downloadedBytes] of [totalBytes] so far. */
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : RecipeModelState {
        /** How much is done, from 0 to 1. */
        val progress: Float get() = if (totalBytes > 0) (downloadedBytes.toDouble() / totalBytes).toFloat().coerceIn(0f, 1f) else 0f
    }

    /**
     * This phone has [deviceBytes] of memory, less than the [requiredBytes] the model needs to run:
     * it can't be downloaded here.
     */
    data class NotEnoughMemory(val requiredBytes: Long, val deviceBytes: Long) : RecipeModelState

    /** The last download failed (no connection, no space…); it can be tried again. */
    data class DownloadFailed(val sizeBytes: Long) : RecipeModelState
}
