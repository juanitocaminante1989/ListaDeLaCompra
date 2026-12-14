package com.example.listadelacompra.data.ai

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
    private val model = RecipeModelFile(url = "https://example.com/model.gguf", fileName = "model.gguf", sizeBytes = 5, minDeviceMemoryBytes = 100)
    private val enoughMemory = DeviceMemory(totalBytes = 100)

    @AfterTest
    fun cleanUp() {
        listOf("model.gguf", "model.gguf.part", "old-model.gguf").forEach { SystemFileSystem.delete(Path(folder, it), mustExist = false) }
        SystemFileSystem.delete(folder, mustExist = false)
    }

    private fun client(body: ByteArray, status: HttpStatusCode = HttpStatusCode.OK) =
        HttpClient(MockEngine { respond(body, status) }) { expectSuccess = true }

    @Test
    fun `starts as not downloaded and becomes ready once the whole file is there`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), enoughMemory, model, backgroundScope)
        assertEquals(RecipeModelState.NotDownloaded(5), store.state.value)
        assertNull(store.modelPath)

        store.startDownload()
        val end = store.state.first { it !is RecipeModelState.Downloading && it !is RecipeModelState.NotDownloaded }

        assertEquals(RecipeModelState.Ready(5), end)
        assertEquals(Path(folder, "model.gguf").toString(), store.modelPath)
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf.part")))
        // A new store (the app opened again) finds it.
        assertEquals(RecipeModelState.Ready(5), DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), enoughMemory, model, backgroundScope).state.value)
    }

    @Test
    fun `a cut download fails and leaves nothing behind`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3)), ModelDirectory(folder.toString()), enoughMemory, model, backgroundScope)

        store.startDownload()
        val end = store.state.first { it !is RecipeModelState.Downloading && it !is RecipeModelState.NotDownloaded }

        assertEquals(RecipeModelState.DownloadFailed(5), end)
        assertNull(store.modelPath)
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf")))
        assertFalse(SystemFileSystem.exists(Path(folder, "model.gguf.part")))
    }

    @Test
    fun `a server error fails the download`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(), HttpStatusCode.NotFound), ModelDirectory(folder.toString()), enoughMemory, model, backgroundScope)

        store.startDownload()

        assertEquals(RecipeModelState.DownloadFailed(5), store.state.first { it is RecipeModelState.DownloadFailed || it is RecipeModelState.Ready })
    }

    @Test
    fun `deleting removes the model`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), enoughMemory, model, backgroundScope)
        store.startDownload()
        store.state.first { it is RecipeModelState.Ready }

        store.delete()

        assertEquals(RecipeModelState.NotDownloaded(5), store.state.value)
        assertTrue(store.modelPath == null && !SystemFileSystem.exists(Path(folder, "model.gguf")))
    }

    @Test
    fun `a phone without the memory the model needs can't download it`() = runTest {
        val store = DownloadedRecipeModelStore(client(byteArrayOf(1, 2, 3, 4, 5)), ModelDirectory(folder.toString()), DeviceMemory(99), model, backgroundScope)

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

        val store = DownloadedRecipeModelStore(client(byteArrayOf()), ModelDirectory(folder.toString()), enoughMemory, model, backgroundScope)
        testScheduler.runCurrent()

        assertFalse(SystemFileSystem.exists(Path(folder, "old-model.gguf")))
        assertEquals(RecipeModelState.Ready(5), store.state.value)
        assertTrue(SystemFileSystem.exists(Path(folder, "model.gguf")))
    }
}
