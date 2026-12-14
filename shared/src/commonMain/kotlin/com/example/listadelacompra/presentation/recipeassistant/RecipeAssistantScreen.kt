package com.example.listadelacompra.presentation.recipeassistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.domain.model.RecipeGap
import com.example.listadelacompra.domain.recipe.RecipeModelOption
import com.example.listadelacompra.domain.recipe.RecipeModelState
import com.example.listadelacompra.domain.recipe.ingredientsWithoutAmount
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.formatQuantity
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.quantityText
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 20.dp

/**
 * Writes a recipe as free text and has the on-device model read it: it shows what it understood,
 * asks for what is missing and, once the recipe is complete (or the user wants to review it as
 * is), hands it to [onDraftReady] to open the editor. The first time it offers to download the
 * model; from here it can be deleted again. The model can be chosen among several (bigger is
 * more accurate and slower); on a phone without the memory to run one, it says so.
 */
@Composable
fun RecipeAssistantScreen(
    onBackClick: () -> Unit,
    onDraftReady: (RecipeDraft) -> Unit,
    viewModel: RecipeAssistantViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceContainerLowest,
        unfocusedContainerColor = colors.surfaceContainerLowest
    )

    LaunchedEffect(uiState.readyDraft) {
        uiState.readyDraft?.let { draft ->
            viewModel.onEditorOpened()
            onDraftReady(draft)
        }
    }

    Scaffold(containerColor = colors.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onClick = onBackClick, colors = headerButtonColors(), shape = HeaderButtonShape) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.close))
                }
                Text(
                    stringResource(Res.string.recipe_assistant_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
            }

            if (uiState.canChooseModel) {
                ModelChooser(uiState.models, uiState.selectedModelId, viewModel::selectModel)
            }

            when (val model = uiState.model) {
                is RecipeModelState.NotDownloaded -> ModelDownloadCard(model.sizeBytes, failed = false, onDownload = viewModel::downloadModel)
                is RecipeModelState.DownloadFailed -> ModelDownloadCard(model.sizeBytes, failed = true, onDownload = viewModel::downloadModel)
                is RecipeModelState.Downloading -> ModelDownloadingCard(model, onCancel = viewModel::cancelDownload)
                is RecipeModelState.NotEnoughMemory -> NotEnoughMemoryCard(model)
                is RecipeModelState.Ready -> {
                    when (val step = uiState.step) {
                        AssistantStep.Writing -> WritingStep(uiState, fieldColors, viewModel::onTextChange, viewModel::read)
                        AssistantStep.Reading -> ReadingStep(onCancel = viewModel::cancelReading)
                        is AssistantStep.Asking -> AskingStep(
                            step = step,
                            answers = uiState.answers,
                            fieldColors = fieldColors,
                            onAnswerChange = viewModel::onAnswerChange,
                            onSend = viewModel::sendAnswers,
                            onReviewNow = viewModel::reviewNow,
                            onStartOver = viewModel::startOver
                        )
                        AssistantStep.Failed -> FailedStep(onRetry = viewModel::retry, onStartOver = viewModel::startOver)
                    }
                    if (uiState.step == AssistantStep.Writing) {
                        TextButton(onClick = { confirmingDelete = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text(stringResource(Res.string.recipe_model_delete), color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (confirmingDelete) {
        val size = (uiState.model as? RecipeModelState.Ready)?.sizeBytes ?: 0L
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(Res.string.recipe_model_delete_title)) },
            text = { Text(stringResource(Res.string.recipe_model_delete_message, gigabytes(size))) },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    viewModel.deleteModel()
                }) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(Res.string.cancel)) }
            }
        )
    }
}

/** Explains that the AI runs on the phone and offers to download the model, saying how big it is. */
@Composable
private fun ModelDownloadCard(sizeBytes: Long, failed: Boolean, onDownload: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.size(32.dp))
            Text(stringResource(Res.string.recipe_model_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                stringResource(Res.string.recipe_model_description, gigabytes(sizeBytes)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            if (failed) {
                Text(stringResource(Res.string.recipe_model_download_failed), style = MaterialTheme.typography.bodyMedium, color = colors.error)
            }
            Button(onClick = onDownload, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.recipe_model_download, gigabytes(sizeBytes)), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/**
 * The models that can read recipes, as chips with their size (or that they are downloaded); the
 * selected one is the one the rest of the screen is about.
 */
@Composable
private fun ModelChooser(models: List<RecipeModelOption>, selectedId: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(Res.string.recipe_model_chooser_title))
        FilterChipRow(horizontalPadding = 0.dp) {
            models.forEach { option ->
                val detail = if (option.isDownloaded) stringResource(Res.string.recipe_model_downloaded) else gigabytes(option.sizeBytes)
                FilterOptionChip(
                    label = stringResource(Res.string.recipe_model_chip, option.name, detail),
                    selected = option.id == selectedId,
                    onClick = { onSelect(option.id) }
                )
            }
        }
        Text(
            stringResource(Res.string.recipe_model_chooser_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Tells that this phone hasn't the memory to run the model, how much it needs and how much there is. */
@Composable
private fun NotEnoughMemoryCard(state: RecipeModelState.NotEnoughMemory) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Memory, contentDescription = null, tint = colors.error, modifier = Modifier.size(32.dp))
            Text(stringResource(Res.string.recipe_model_not_enough_memory_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                stringResource(
                    Res.string.recipe_model_not_enough_memory_message,
                    gigabytes(state.requiredBytes),
                    gigabytes(state.deviceBytes)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}

/** The download's progress, with the way to stop it. */
@Composable
private fun ModelDownloadingCard(state: RecipeModelState.Downloading, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.recipe_model_title), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
            Text(
                stringResource(Res.string.recipe_model_downloading, gigabytes(state.downloadedBytes), gigabytes(state.totalBytes)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

/** Where the recipe is written, and the button that has the model read it. */
@Composable
private fun WritingStep(
    uiState: RecipeAssistantUiState,
    fieldColors: TextFieldColors,
    onTextChange: (String) -> Unit,
    onRead: () -> Unit
) {
    Text(
        stringResource(Res.string.recipe_assistant_intro),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    OutlinedTextField(
        value = uiState.text,
        onValueChange = onTextChange,
        label = { Text(stringResource(Res.string.recipe_assistant_text_hint)) },
        minLines = 8,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp)
    )
    Button(onClick = onRead, enabled = uiState.canRead, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(Res.string.recipe_assistant_read), modifier = Modifier.padding(start = 8.dp))
    }
}

/** Shown while the model reads; it can take a while on a phone, so it can be stopped. */
@Composable
private fun ReadingStep(onCancel: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
    ) {
        CircularProgressIndicator()
        Text(stringResource(Res.string.recipe_assistant_reading), fontWeight = FontWeight.Bold)
        Text(
            stringResource(Res.string.recipe_assistant_reading_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
    }
}

/** What the model understood, and a question with its answer field for each gap. */
@Composable
private fun AskingStep(
    step: AssistantStep.Asking,
    answers: Map<RecipeGap, String>,
    fieldColors: TextFieldColors,
    onAnswerChange: (RecipeGap, String) -> Unit,
    onSend: () -> Unit,
    onReviewNow: () -> Unit,
    onStartOver: () -> Unit
) {
    DraftSummary(step.draft)
    SectionLabel(stringResource(Res.string.recipe_assistant_questions_title))
    Text(
        stringResource(Res.string.recipe_assistant_questions_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    step.gaps.forEach { gap ->
        OutlinedTextField(
            value = answers[gap].orEmpty(),
            onValueChange = { onAnswerChange(gap, it) },
            label = { Text(gapQuestion(gap, step.draft)) },
            placeholder = { Text(stringResource(Res.string.recipe_assistant_answer_hint)) },
            minLines = if (gap == RecipeGap.STEPS || gap == RecipeGap.INGREDIENTS) 3 else 1,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
    }
    Button(onClick = onSend, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.recipe_assistant_send_answers))
    }
    OutlinedButton(onClick = onReviewNow, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.recipe_assistant_review_now))
    }
    TextButton(onClick = onStartOver, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.recipe_assistant_start_over))
    }
}

/** The draft as read so far: name, servings and time, each ingredient with its amount, and how many steps. */
@Composable
private fun DraftSummary(draft: RecipeDraft) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(Res.string.recipe_assistant_understood).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary
            )
            Text(
                draft.name.ifBlank { stringResource(Res.string.recipe_assistant_unnamed) },
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            val meta = listOfNotNull(
                draft.servings?.let { pluralStringResource(Res.plurals.servings_for, it, it) },
                draft.prepMinutes?.let { pluralStringResource(Res.plurals.minutes_short, it, it) },
                draft.steps.size.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.recipe_assistant_steps, it, it) }
            )
            if (meta.isNotEmpty()) {
                Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (draft.ingredients.isEmpty()) {
                Text(stringResource(Res.string.recipe_assistant_no_ingredients), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            draft.ingredients.forEach { ingredient ->
                val quantity = ingredient.quantity
                val unit = ingredient.unit
                val amount = if (quantity != null && unit != null) " · " + quantityText(unit, quantity.toDouble()) else ""
                Text("• ${ingredient.name}$amount", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Shown when the model couldn't read the recipe: try again, or go back to change the text. */
@Composable
private fun FailedStep(onRetry: () -> Unit, onStartOver: () -> Unit) {
    Text(stringResource(Res.string.recipe_assistant_failed), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
    Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.recipe_assistant_retry)) }
    TextButton(onClick = onStartOver, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.recipe_assistant_start_over)) }
}

/** The question the assistant asks for [gap]; the quantities one names the ingredients lacking them. */
@Composable
private fun gapQuestion(gap: RecipeGap, draft: RecipeDraft): String = when (gap) {
    RecipeGap.NAME -> stringResource(Res.string.recipe_gap_name)
    RecipeGap.INGREDIENTS -> stringResource(Res.string.recipe_gap_ingredients)
    RecipeGap.QUANTITIES -> stringResource(
        Res.string.recipe_gap_quantities,
        draft.ingredientsWithoutAmount().joinToString(", ") { it.name }
    )
    RecipeGap.SERVINGS -> stringResource(Res.string.recipe_gap_servings)
    RecipeGap.PREP_MINUTES -> stringResource(Res.string.recipe_gap_prep_minutes)
    RecipeGap.STEPS -> stringResource(Res.string.recipe_gap_steps)
}

/** [bytes] as gigabytes with one decimal, in the language's decimal separator ("1,1 GB"). */
@Composable
private fun gigabytes(bytes: Long): String = stringResource(
    Res.string.size_gigabytes,
    formatQuantity(bytes / 1_000_000_000.0, stringResource(Res.string.decimal_separator).first())
)
