package com.example.listadelacompra.data.ai

import com.example.listadelacompra.domain.recipe.RecipeModelState
import com.example.listadelacompra.domain.recipe.RecipeModelStore
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

/** Read from the network this many bytes at a time. */
private const val BUFFER_SIZE = 64 * 1024

/** The progress is told every this many bytes, not on every read, so the screen isn't flooded. */
private const val REPORT_EVERY = 1024 * 1024

/**
 * Keeps the recipe [model] in [directory], downloading it with [client] when asked. The download
 * runs in [scope], not in a screen's, so it goes on while the app is open; it is written to a
 * ".part" file that only takes the model's name once it has exactly the expected size, so a cut
 * download is never taken for the model. A phone with less memory than the model needs
 * ([DeviceMemory]) can't download or load it: the state says so instead. Any other file in
 * [directory] (an earlier model, a cut download) is deleted when the store starts.
 */
class DownloadedRecipeModelStore(
    private val client: HttpClient,
    directory: ModelDirectory,
    private val deviceMemory: DeviceMemory,
    private val model: RecipeModelFile = RecipeModelFile.DEFAULT,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : RecipeModelStore {

    private val folder = Path(directory.path)
    private val file = Path(folder, model.fileName)
    private val partial = Path(folder, model.fileName + ".part")
    private var download: Job? = null

    /** Whether this phone has the memory the model needs. */
    private val fitsDevice = deviceMemory.totalBytes >= model.minDeviceMemoryBytes

    private val mutableState = MutableStateFlow(if (fitsDevice && isComplete()) ready() else idle())
    override val state: StateFlow<RecipeModelState> = mutableState.asStateFlow()

    init {
        scope.launch { removeOtherFiles() }
    }

    /** The model file's path once it is fully downloaded and the phone can run it, null otherwise. */
    val modelPath: String? get() = file.toString().takeIf { fitsDevice && isComplete() }

    override fun startDownload() {
        if (!fitsDevice || download?.isActive == true) return
        if (isComplete()) {
            mutableState.value = ready()
            return
        }
        mutableState.value = RecipeModelState.Downloading(0, model.sizeBytes)
        download = scope.launch {
            try {
                fetch()
                mutableState.value = ready()
            } catch (e: CancellationException) {
                SystemFileSystem.delete(partial, mustExist = false)
                throw e
            } catch (e: Exception) {
                SystemFileSystem.delete(partial, mustExist = false)
                mutableState.value = RecipeModelState.DownloadFailed(model.sizeBytes)
            }
        }
    }

    override fun cancelDownload() {
        download?.cancel()
        download = null
        if (!isComplete()) mutableState.value = idle()
    }

    override suspend fun delete() {
        download?.cancel()
        download = null
        withContext(Dispatchers.IO) {
            SystemFileSystem.delete(partial, mustExist = false)
            SystemFileSystem.delete(file, mustExist = false)
        }
        mutableState.value = idle()
    }

    /** Downloads the model to [partial], telling the progress, and gives it its name when complete. */
    private suspend fun fetch() {
        SystemFileSystem.createDirectories(folder)
        client.prepareGet(model.url).execute { response ->
            val total = response.headers["Content-Length"]?.toLongOrNull() ?: model.sizeBytes
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(BUFFER_SIZE)
            var downloaded = 0L
            var reported = 0L
            SystemFileSystem.sink(partial).buffered().use { sink ->
                while (true) {
                    val read = channel.readAvailable(buffer)
                    if (read == -1) break
                    sink.write(buffer, 0, read)
                    downloaded += read
                    if (downloaded - reported >= REPORT_EVERY) {
                        reported = downloaded
                        mutableState.value = RecipeModelState.Downloading(downloaded, total)
                    }
                }
            }
            check(downloaded == model.sizeBytes) { "Downloaded $downloaded bytes, expected ${model.sizeBytes}" }
        }
        SystemFileSystem.atomicMove(partial, file)
    }

    private fun isComplete(): Boolean = SystemFileSystem.metadataOrNull(file)?.size == model.sizeBytes

    private fun ready() = RecipeModelState.Ready(model.sizeBytes)

    /**
     * Deletes what the folder holds besides the model and its download: models the app used
     * before, so they don't take gigabytes for nothing. When the phone can't run the model, the
     * model goes too.
     */
    private fun removeOtherFiles() {
        if (!SystemFileSystem.exists(folder)) return
        SystemFileSystem.list(folder)
            .filter { !fitsDevice || (it.name != file.name && it.name != partial.name) }
            .forEach { SystemFileSystem.delete(it, mustExist = false) }
    }

    /** The state without the model: missing, or out of reach on a phone with too little memory. */
    private fun idle(): RecipeModelState =
        if (fitsDevice) RecipeModelState.NotDownloaded(model.sizeBytes)
        else RecipeModelState.NotEnoughMemory(requiredBytes = model.minDeviceMemoryBytes, deviceBytes = deviceMemory.totalBytes)
}
