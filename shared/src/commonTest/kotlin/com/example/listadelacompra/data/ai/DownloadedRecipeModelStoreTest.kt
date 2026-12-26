package com.example.listadelacompra.data.ai

import com.example.listadelacompra.domain.recipe.RecipeModelOption
import com.example.listadelacompra.domain.recipe.RecipeModelState
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DownloadedRecipeModelStoreTest {

    private val folder = Path(SystemTemporaryDirectory, "recipe-model-test-${Random.nextLong().toULong()}")
    private val model = RecipeModelFile(id = "small", name = "Small", url = "https://example.com/model.gguf", fileName = "model.gguf", sizeBytes = 5, minDeviceMemoryBytes = 100)
    private val bigModel = RecipeModelFile(id = "big", name = "Big", url = "https://example.com/big.gguf", fileName = "big.gguf", sizeBytes = 7, minDeviceMemoryBytes = 200)
    private val enoughMemory = DeviceMemory(totalBytes = 100)

    @AfterTest
    fun cleanUp() {
        listOf("model.gguf", "model.gguf.part", "old-model.gguf", "big.gguf", "big.gguf.part").forEach { SystemFileSystem.delete(Path(folder, it), mustExist = false) }
        SystemFileSystem.delete(folder, mustExist = false)
    }

    private fun client(body: ByteArray, status: HttpStatusCode = HttpStatusCode.OK) =
        HttpClient(MockEngine { respond(body, status) }) { expectSuccess = true }

    @Test
    fun `starts as not downloaded and becomes ready once the whole file is there`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), enoughMemory, listOf(model), backgroundScope)
        assertEquals(RecipeModelState.NotDownloaded(5), store.state.value)
        assertNull(store.modelPath)

        store.startDownload()
        val end = store.state.first { it !is RecipeModelState.Downloading && it !is RecipeModelState.NotDownloaded }

        assertEquals(RecipeModelState.Ready(5), end)
        assertEquals(Path(folder, "model.gguf").toString(), store.modelPath)
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf.part")))
        // A new store (the app opened again) finds it.
        assertEquals(RecipeModelState.Ready(5), DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), enoughMemory, listOf(model), backgroundScope).state.value)
    }

    @Test
    fun `a cut download fails and leaves nothing behind`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3)), ModelDirectory(folder.toString()), enoughMemory, listOf(model), backgroundScope)

        store.startDownload()
        val end = store.state.first { it !is RecipeModelState.Downloading && it !is RecipeModelState.NotDownloaded }

        assertEquals(RecipeModelState.DownloadFailed(5), end)
        assertNull(store.modelPath)
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf")))
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf.part")))
    }

    @Test
    fun `a server error fails the download`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(), HttpStatusCode.NotFound), ModelDirectory(folder.toString()), enoughMemory, listOf(model), backgroundScope)

        store.startDownload()

        assertEquals(RecipeModelState.DownloadFailed(5), store.state.first { it is RecipeModelState.DownloadFailed || it is RecipeModelState.Ready })
    }

    @Test
    fun `deleting removes the model`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), enoughMemory, listOf(model), backgroundScope)
        store.startDownload()
        store.state.first { it is RecipeModelState.Ready }

        store.delete()

        assertEquals(RecipeModelState.NotDownloaded(5), store.state.value)
        assertTrue(store.modelPath == null && !SystemFileSystem.exists(Path(folder, "model.gguf")))
    }

    @Test
    fun `a phone without the memory the model needs can't download it`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), DeviceMemory(99), listOf(model), backgroundScope)

        store.startDownload()
        testScheduler.runCurrent()

        assertEquals(RecipeModelState.NotEnoughMemory(requiredBytes = 100, deviceBytes = 99), store.state.value)
        assertNull(store.modelPath)
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf")))
    }

    @Test
    fun `models used before are deleted when the store starts`() = runTest {
        SystemFileSystem.createDirectories(folder)
        listOf("old-model.gguf", "model.gguf").forEach { name ->
            SystemFileSystem.sink(Path(folder, name)).buffered().use { it.write(byteArrayOf(1, 2, 3, 4, 5)) }
        }

        val store = DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), enoughMemory, listOf(model), backgroundScope)
        testScheduler.runCurrent()

        assertFalse(SystemFileSystem.exists(Path(folder, "old-model.gguf")))
        assertEquals(RecipeModelState.Ready(5), store.state.value)
        assertTrue(SystemFileSystem.exists(Path(folder, "model.gguf")))
    }

    private fun writeFile(name: String, bytes: Int) {
        SystemFileSystem.createDirectories(folder)
        SystemFileSystem.sink(Path(folder, name)).buffered().use { it.write(ByteArray(bytes)) }
    }

    @Test
    fun `offers every model, starting with a downloaded one that fits`() = runTest {
        writeFile("big.gguf", 7)

        val store = DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), DeviceMemory(200), listOf(model, bigModel), backgroundScope)

        assertEquals("big", store.selectedModelId.value)
        assertEquals(RecipeModelState.Ready(7), store.state.value)
        assertEquals(Path(folder, "big.gguf").toString(), store.modelPath)
        assertEquals(
            listOf(
                RecipeModelOption("small", "Small", 5, 100, fitsDevice = true, isDownloaded = false),
                RecipeModelOption("big", "Big", 7, 200, fitsDevice = true, isDownloaded = true)
            ),
            store.models.value
        )
    }

    @Test
    fun `with nothing downloaded, starts with the first model the phone can run`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), DeviceMemory(150), listOf(bigModel, model), backgroundScope)

        assertEquals("small", store.selectedModelId.value)
    }

    @Test
    fun `selecting a model switches the state, the path and what is downloaded`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), DeviceMemory(150), listOf(model, bigModel), backgroundScope)
        store.startDownload()
        store.state.first { it is RecipeModelState.Ready }

        store.select("big")

        assertEquals("big", store.selectedModelId.value)
        assertEquals(RecipeModelState.NotEnoughMemory(requiredBytes = 200, deviceBytes = 150), store.state.value)
        assertNull(store.modelPath)
        assertEquals(listOf(true, false), store.models.value.map { it.isDownloaded })

        store.select("small")

        assertEquals(RecipeModelState.Ready(5), store.state.value)
    }

    @Test
    fun `the model can't be changed during a download`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), DeviceMemory(200), listOf(model, bigModel), backgroundScope)

        store.startDownload()
        store.select("big")

        assertEquals("small", store.selectedModelId.value)
    }

    @Test
    fun `cleaning keeps every model of the catalogue the phone can run`() = runTest {
        writeFile("model.gguf", 5)
        writeFile("big.gguf", 7)
        writeFile("big.gguf.part", 3)
        writeFile("old-model.gguf", 1)

        DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), DeviceMemory(200), listOf(model, bigModel), backgroundScope)
        testScheduler.runCurrent()

        assertTrue(SystemFileSystem.exists(Path(folder, "model.gguf")))
        assertTrue(SystemFileSystem.exists(Path(folder, "big.gguf")))
        assertFalse(SystemFileSystem.exists(Path(folder, "big.gguf.part")))
        assertFalse(SystemFileSystem.exists(Path(folder, "old-model.gguf")))
    }
}
