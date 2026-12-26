package com.example.listadelacompra.data.ai

import com.example.listadelacompra.domain.recipe.RecipeModelOption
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
 * Keeps the recipe models of [catalogue] in [directory], downloading the selected one with
 * [client] when asked. The download runs in [scope], not in a screen's, so it goes on while the
 * app is open; it is written to a ".part" file that only takes the model's name once it has
 * exactly the expected size, so a cut download is never taken for a model. A model needing more
 * memory than the phone has ([DeviceMemory]) can't be downloaded or loaded: its state says so
 * instead. When the store starts it deletes every other file in [directory] (models no longer
 * offered, cut downloads, models this phone can't run) and selects a downloaded model that fits,
 * or else the first of [catalogue] that fits, or else the first one.
 */
class DownloadedRecipeModelStore(
    private val client: HttpClient,
    directory: ModelDirectory,
    private val deviceMemory: DeviceMemory,
    private val catalogue: List<RecipeModelFile> = RecipeModelFile.ALL,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : RecipeModelStore {

    private val folder = Path(directory.path)
    private var download: Job? = null
    private var selected: RecipeModelFile = catalogue.firstOrNull { fits(it) && isComplete(it) }
        ?: catalogue.firstOrNull { fits(it) }
        ?: catalogue.first()

    private val mutableModels = MutableStateFlow(options())
    override val models: StateFlow<List<RecipeModelOption>> = mutableModels.asStateFlow()

    private val mutableSelectedId = MutableStateFlow(selected.id)
    override val selectedModelId: StateFlow<String> = mutableSelectedId.asStateFlow()

    private val mutableState = MutableStateFlow(stateOf(selected))
    override val state: StateFlow<RecipeModelState> = mutableState.asStateFlow()

    init {
        scope.launch {
            removeOtherFiles()
            mutableModels.value = options()
        }
    }

    /** The selected model's file path once it is fully downloaded and the phone can run it, null otherwise. */
    val modelPath: String? get() = selected.takeIf { fits(it) && isComplete(it) }?.let { fileOf(it).toString() }

    override fun select(modelId: String) {
        if (download?.isActive == true) return
        val model = catalogue.firstOrNull { it.id == modelId } ?: return
        selected = model
        mutableSelectedId.value = model.id
        mutableState.value = stateOf(model)
    }

    override fun startDownload() {
        val model = selected
        if (!fits(model) || download?.isActive == true) return
        if (isComplete(model)) {
            mutableState.value = stateOf(model)
            return
        }
        mutableState.value = RecipeModelState.Downloading(0, model.sizeBytes)
        download = scope.launch {
            try {
                fetch(model)
                mutableState.value = stateOf(model)
            } catch (e: CancellationException) {
                SystemFileSystem.delete(partialOf(model), mustExist = false)
                throw e
            } catch (e: Exception) {
                SystemFileSystem.delete(partialOf(model), mustExist = false)
                mutableState.value = RecipeModelState.DownloadFailed(model.sizeBytes)
            }
            mutableModels.value = options()
        }
    }

    override fun cancelDownload() {
        download?.cancel()
        download = null
        mutableState.value = stateOf(selected)
    }

    override suspend fun delete() {
        download?.cancel()
        download = null
        val model = selected
        withContext(Dispatchers.IO) {
            SystemFileSystem.delete(partialOf(model), mustExist = false)
            SystemFileSystem.delete(fileOf(model), mustExist = false)
        }
        mutableState.value = stateOf(model)
        mutableModels.value = options()
    }

    /** Downloads [model] to its ".part" file, telling the progress, and gives it its name when complete. */
    private suspend fun fetch(model: RecipeModelFile) {
        val partial = partialOf(model)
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
        SystemFileSystem.atomicMove(partial, fileOf(model))
    }

    /**
     * Deletes what the folder holds besides the models of the catalogue this phone can run:
     * models the app used before, cut downloads, models too big for this phone.
     */
    private fun removeOtherFiles() {
        if (!SystemFileSystem.exists(folder)) return
        val kept = catalogue.filter(::fits).map { it.fileName }.toSet()
        SystemFileSystem.list(folder)
            .filter { it.name !in kept }
            .forEach { SystemFileSystem.delete(it, mustExist = false) }
    }

    private fun options() = catalogue.map {
        RecipeModelOption(
            id = it.id,
            name = it.name,
            sizeBytes = it.sizeBytes,
            requiredMemoryBytes = it.minDeviceMemoryBytes,
            fitsDevice = fits(it),
            isDownloaded = fits(it) && isComplete(it)
        )
    }

    /** The state of [model] when it isn't downloading: ready, missing or out of reach on this phone. */
    private fun stateOf(model: RecipeModelFile): RecipeModelState = when {
        !fits(model) -> RecipeModelState.NotEnoughMemory(requiredBytes = model.minDeviceMemoryBytes, deviceBytes = deviceMemory.totalBytes)
        isComplete(model) -> RecipeModelState.Ready(model.sizeBytes)
        else -> RecipeModelState.NotDownloaded(model.sizeBytes)
    }

    private fun fits(model: RecipeModelFile) = deviceMemory.totalBytes >= model.minDeviceMemoryBytes

    private fun isComplete(model: RecipeModelFile) = SystemFileSystem.metadataOrNull(fileOf(model))?.size == model.sizeBytes

    private fun fileOf(model: RecipeModelFile) = Path(folder, model.fileName)

    private fun partialOf(model: RecipeModelFile) = Path(folder, model.fileName + ".part")
}
