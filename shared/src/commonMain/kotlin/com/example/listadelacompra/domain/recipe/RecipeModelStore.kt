package com.example.listadelacompra.domain.recipe

import kotlinx.coroutines.flow.StateFlow

/**
 * The language model that reads recipes ([RecipeInterpreter]), kept on the phone. It doesn't
 * come with the app: it is downloaded once, on demand, and can be deleted to free space.
 */
interface RecipeModelStore {
    /** Whether the model is on the phone, being downloaded or not there. */
    val state: StateFlow<RecipeModelState>

    /** Starts downloading the model, unless it is already there or on its way. Keeps going while the app runs. */
    fun startDownload()

    /** Stops a download in progress and throws away what came of it. */
    fun cancelDownload()

    /** Deletes the model from the phone (and any half download). */
    suspend fun delete()
}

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
