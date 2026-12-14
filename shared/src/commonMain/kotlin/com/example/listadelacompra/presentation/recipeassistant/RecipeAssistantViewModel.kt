package com.example.listadelacompra.presentation.recipeassistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.model.RecipeGap
import com.example.listadelacompra.domain.recipe.RecipeModelOption
import com.example.listadelacompra.domain.recipe.RecipeModelState
import com.example.listadelacompra.domain.recipe.gaps
import com.example.listadelacompra.domain.recipe.textWithAnswers
import com.example.listadelacompra.domain.usecase.recipe.CancelRecipeModelDownloadUseCase
import com.example.listadelacompra.domain.usecase.recipe.DeleteRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.DownloadRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipeModelStateUseCase
import com.example.listadelacompra.domain.usecase.recipe.GetRecipeModelsUseCase
import com.example.listadelacompra.domain.usecase.recipe.SelectRecipeModelUseCase
import com.example.listadelacompra.domain.usecase.recipe.InterpretRecipeTextUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where the conversation with the assistant is. */
sealed interface AssistantStep {
    /** The user is writing the recipe. */
    data object Writing : AssistantStep

    /** The model is reading what was written (takes seconds). */
    data object Reading : AssistantStep

    /** The model read [draft], which still lacks [gaps]: the assistant asks for them. */
    data class Asking(val draft: RecipeDraft, val gaps: List<RecipeGap>) : AssistantStep

    /** The model couldn't read it; what was written is kept to try again. */
    data object Failed : AssistantStep
}

/** What the recipe assistant shows. */
data class RecipeAssistantUiState(
    /** The state of the selected model. */
    val model: RecipeModelState = RecipeModelState.NotDownloaded(0),
    /** The models that can be chosen to read recipes. */
    val models: List<RecipeModelOption> = emptyList(),
    val selectedModelId: String = "",
    /** The recipe as the user writes it. */
    val text: String = "",
    val step: AssistantStep = AssistantStep.Writing,
    /** What the user is answering to each gap being asked. */
    val answers: Map<RecipeGap, String> = emptyMap(),
    /** Set once the recipe is ready to review, so the screen opens the editor with it. */
    val readyDraft: RecipeDraft? = null
) {
    val canRead: Boolean get() = model is RecipeModelState.Ready && text.isNotBlank() && step == AssistantStep.Writing

    /** The model can be changed only while writing and not downloading, so nothing in progress is cut. */
    val canChooseModel: Boolean get() = models.size > 1 && step == AssistantStep.Writing && model !is RecipeModelState.Downloading
}

/** The part of the state the assistant itself keeps; the model's state comes from its store. */
private data class Conversation(
    val text: String = "",
    /** What the model reads: the text plus every answer given so far. */
    val source: String = "",
    val step: AssistantStep = AssistantStep.Writing,
    val answers: Map<RecipeGap, String> = emptyMap(),
    /** Gaps the user left unanswered, not asked again. */
    val skipped: Set<RecipeGap> = emptySet(),
    val readyDraft: RecipeDraft? = null
)

/**
 * Turns a recipe written as free text into a draft with the on-device model: reads it, asks for
 * whatever it doesn't say (each answer is read again together with the text, so the user can
 * answer in their own words) and hands the draft to the editor to review and save. A gap left
 * blank isn't asked again. The model is chosen, downloaded and deleted from here.
 */
class RecipeAssistantViewModel(
    getModelState: GetRecipeModelStateUseCase,
    getModels: GetRecipeModelsUseCase,
    private val selectModel: SelectRecipeModelUseCase,
    private val interpret: InterpretRecipeTextUseCase,
    private val downloadModel: DownloadRecipeModelUseCase,
    private val cancelModelDownload: CancelRecipeModelDownloadUseCase,
    private val deleteModel: DeleteRecipeModelUseCase
) : ViewModel() {

    private val conversation = MutableStateFlow(Conversation())
    private var reading: Job? = null

    val uiState: StateFlow<RecipeAssistantUiState> = combine(getModelState(), getModels(), conversation) { model, (models, selectedId), current ->
        RecipeAssistantUiState(
            model = model,
            models = models,
            selectedModelId = selectedId,
            text = current.text,
            step = current.step,
            answers = current.answers,
            readyDraft = current.readyDraft
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipeAssistantUiState(model = getModelState().value))

    fun onTextChange(text: String) = conversation.update { it.copy(text = text) }

    /** Reads the written recipe from scratch. */
    fun read() {
        if (!uiState.value.canRead) return
        val text = conversation.value.text.trim()
        conversation.update { it.copy(source = text, answers = emptyMap(), skipped = emptySet()) }
        readSource()
    }

    fun onAnswerChange(gap: RecipeGap, answer: String) =
        conversation.update { it.copy(answers = it.answers + (gap to answer)) }

    /**
     * Reads the recipe again with the answers given; the gaps left blank are skipped from now on.
     * With every gap skipped, the draft as it is goes to the editor.
     */
    fun sendAnswers() {
        val current = conversation.value
        val asking = current.step as? AssistantStep.Asking ?: return
        val given = current.answers.filterKeys { it in asking.gaps }.filterValues { it.isNotBlank() }
        val skipped = current.skipped + asking.gaps.filterNot { it in given }
        if (given.isEmpty()) {
            conversation.update { it.copy(skipped = skipped, readyDraft = asking.draft) }
            return
        }
        conversation.update {
            it.copy(source = textWithAnswers(it.source, given), answers = emptyMap(), skipped = skipped)
        }
        readSource()
    }

    /** Opens the draft read so far in the editor without answering what is missing. */
    fun reviewNow() {
        val asking = conversation.value.step as? AssistantStep.Asking ?: return
        conversation.update { it.copy(readyDraft = asking.draft) }
    }

    /** Called once the editor is open, so going back here doesn't open it again. */
    fun onEditorOpened() = conversation.update { it.copy(readyDraft = null) }

    /** Stops the model and goes back to writing. */
    fun cancelReading() {
        reading?.cancel()
        reading = null
        conversation.update { it.copy(step = AssistantStep.Writing) }
    }

    /** Tries reading again after a failure, with everything answered so far. */
    fun retry() {
        if (conversation.value.step == AssistantStep.Failed) readSource()
    }

    /** Back to writing, keeping the text, to change it and start over. */
    fun startOver() {
        reading?.cancel()
        reading = null
        conversation.update { it.copy(step = AssistantStep.Writing, answers = emptyMap(), skipped = emptySet()) }
    }

    /** Chooses the model [modelId] to read recipes; only while writing (see [RecipeAssistantUiState.canChooseModel]). */
    fun selectModel(modelId: String) {
        if (uiState.value.canChooseModel) selectModel.invoke(modelId)
    }

    fun downloadModel() = downloadModel.invoke()

    fun cancelDownload() = cancelModelDownload()

    fun deleteModel() {
        viewModelScope.launch { deleteModel.invoke() }
    }

    /** Has the model read the text and answers so far, then asks what is missing or opens the editor. */
    private fun readSource() {
        reading?.cancel()
        conversation.update { it.copy(step = AssistantStep.Reading) }
        reading = viewModelScope.launch {
            val draft = try {
                interpret(conversation.value.source)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                conversation.update { it.copy(step = AssistantStep.Failed) }
                return@launch
            }
            conversation.update { current ->
                val gaps = draft.gaps(current.skipped)
                if (gaps.isEmpty()) {
                    current.copy(step = AssistantStep.Writing, readyDraft = draft)
                } else {
                    current.copy(step = AssistantStep.Asking(draft, gaps), answers = emptyMap())
                }
            }
        }
    }
}
