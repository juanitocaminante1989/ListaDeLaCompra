package com.example.listadelacompra.presentation.recipeassistant

import com.example.listadelacompra.domain.model.DraftIngredient
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.model.RecipeGap
import com.example.listadelacompra.domain.recipe.RecipeInterpretationException
import com.example.listadelacompra.domain.recipe.RecipeModelState
import com.example.listadelacompra.domain.usecase.fakes.FakeRecipeInterpreter
import com.example.listadelacompra.domain.usecase.fakes.FakeRecipeModelStore
import com.example.listadelacompra.domain.usecase.fakes.InMemoryItems
import com.example.listadelacompra.domain.usecase.recipe.CancelRecipeModelDownloadUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.DownloadRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipeModelStateUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipeModelsUseCase
import com.example.listadelacompra.domain.usecase.recipe.SelectRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.InterpretRecipeTextUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RecipeAssistantViewModelTest {

    private val complete = RecipeDraft(
        name = "Tortilla",
        servings = 4,
        prepMinutes = 30,
        ingredients = listOf(DraftIngredient("Huevo", 6, ItemUnit.UNITS)),
        steps = listOf("Batir", "Cuajar")
    )
    private val store = FakeRecipeModelStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.assistant(interpreter: FakeRecipeInterpreter): RecipeAssistantViewModel {
        val viewModel = RecipeAssistantViewModel(
            getModelState = GetRecipeModelStateUseCase(store),
            getModels = GetRecipeModelsUseCase(store),
            selectModel = SelectRecipeModelUseCase(store),
            interpret = InterpretRecipeTextUseCase(interpreter, InMemoryItems()),
            downloadModel = DownloadRecipeModelUseCase(store),
            cancelModelDownload = CancelRecipeModelDownloadUseCase(store),
            deleteModel = DeleteRecipeModelUseCase(interpreter, store)
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `a complete recipe goes straight to the editor`() = runTest {
        val viewModel = assistant(FakeRecipeInterpreter(complete))

        viewModel.onTextChange("Tortilla para 4…")
        viewModel.read()

        assertEquals(complete, viewModel.uiState.value.readyDraft)
        viewModel.onEditorOpened()
        assertNull(viewModel.uiState.value.readyDraft)
    }

    @Test
    fun `what the text doesn't say is asked for`() = runTest {
        val partial = complete.copy(servings = null, steps = emptyList())
        val viewModel = assistant(FakeRecipeInterpreter(partial))

        viewModel.onTextChange("Tortilla con 6 huevos")
        viewModel.read()

        assertEquals(AssistantStep.Asking(partial, listOf(RecipeGap.SERVINGS, RecipeGap.STEPS)), viewModel.uiState.value.step)
        assertNull(viewModel.uiState.value.readyDraft)
    }

    @Test
    fun `answers are read again with the text, and blank ones aren't asked again`() = runTest {
        val partial = complete.copy(servings = null, steps = emptyList())
        val interpreter = FakeRecipeInterpreter(partial, complete.copy(steps = emptyList()))
        val viewModel = assistant(interpreter)
        viewModel.onTextChange("Tortilla con 6 huevos")
        viewModel.read()

        viewModel.onAnswerChange(RecipeGap.SERVINGS, "cuatro")
        viewModel.sendAnswers()

        assertEquals(
            "Tortilla con 6 huevos\n\nAdditional information:\n- Servings (people): cuatro",
            interpreter.texts.last()
        )
        // Steps were left blank: skipped, so the recipe is complete enough to review.
        assertEquals(complete.copy(steps = emptyList()), viewModel.uiState.value.readyDraft)
    }

    @Test
    fun `answering nothing opens the draft as it is`() = runTest {
        val partial = complete.copy(prepMinutes = null)
        val interpreter = FakeRecipeInterpreter(partial)
        val viewModel = assistant(interpreter)
        viewModel.onTextChange("Tortilla")
        viewModel.read()

        viewModel.sendAnswers()

        assertEquals(partial, viewModel.uiState.value.readyDraft)
        assertEquals(1, interpreter.texts.size)
    }

    @Test
    fun `the draft can be reviewed before answering`() = runTest {
        val partial = complete.copy(name = "")
        val viewModel = assistant(FakeRecipeInterpreter(partial))
        viewModel.onTextChange("6 huevos")
        viewModel.read()

        viewModel.reviewNow()

        assertEquals(partial, viewModel.uiState.value.readyDraft)
    }

    @Test
    fun `reading shows its step and can be cancelled back to writing`() = runTest {
        val interpreter = FakeRecipeInterpreter(complete).apply { gate = CompletableDeferred() }
        val viewModel = assistant(interpreter)
        viewModel.onTextChange("Tortilla")
        viewModel.read()

        assertEquals(AssistantStep.Reading, viewModel.uiState.value.step)
        assertFalse(viewModel.uiState.value.canRead)

        viewModel.cancelReading()
        interpreter.gate?.complete(Unit)

        assertEquals(AssistantStep.Writing, viewModel.uiState.value.step)
        assertNull(viewModel.uiState.value.readyDraft)
        assertEquals("Tortilla", viewModel.uiState.value.text)
    }

    @Test
    fun `a failure keeps the text and can be retried`() = runTest {
        val interpreter = FakeRecipeInterpreter(complete).apply { failure = RecipeInterpretationException("no") }
        val viewModel = assistant(interpreter)
        viewModel.onTextChange("Tortilla")
        viewModel.read()

        assertEquals(AssistantStep.Failed, viewModel.uiState.value.step)

        interpreter.failure = null
        viewModel.retry()

        assertEquals(listOf("Tortilla", "Tortilla"), interpreter.texts)
        assertEquals(complete, viewModel.uiState.value.readyDraft)
    }

    @Test
    fun `nothing is read without text or without the model`() = runTest {
        val interpreter = FakeRecipeInterpreter(complete)
        val viewModel = assistant(interpreter)

        viewModel.read()
        store.state.value = RecipeModelState.NotDownloaded(1_000)
        viewModel.onTextChange("Tortilla")
        viewModel.read()

        assertTrue(interpreter.texts.isEmpty())
    }

    @Test
    fun `the model is downloaded, cancelled and deleted through its store`() = runTest {
        val interpreter = FakeRecipeInterpreter(complete)
        val viewModel = assistant(interpreter)

        viewModel.downloadModel()
        viewModel.cancelDownload()
        viewModel.deleteModel()

        assertEquals(1, store.downloads)
        assertEquals(1, store.cancels)
        assertEquals(1, store.deletes)
        assertTrue(interpreter.released)
        assertEquals(RecipeModelState.NotDownloaded(1_000), viewModel.uiState.value.model)
    }

    @Test
    fun `the model can be chosen while writing, not while reading`() = runTest {
        val interpreter = FakeRecipeInterpreter(complete).apply { gate = CompletableDeferred() }
        val viewModel = assistant(interpreter)
        assertEquals(listOf("small", "big"), viewModel.uiState.value.models.map { it.id })
        assertEquals("small", viewModel.uiState.value.selectedModelId)

        viewModel.selectModel("big")
        assertEquals("big", viewModel.uiState.value.selectedModelId)

        viewModel.onTextChange("Tortilla")
        viewModel.read()
        viewModel.selectModel("small")

        assertEquals("big", viewModel.uiState.value.selectedModelId)
        assertFalse(viewModel.uiState.value.canChooseModel)
    }
}
