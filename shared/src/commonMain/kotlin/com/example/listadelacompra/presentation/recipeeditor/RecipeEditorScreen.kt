package com.example.listadelacompra.presentation.recipeeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.RecipeDraft
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.ServingsStepper
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.recipedetail.cookingSteps

private val ScreenPadding = 20.dp

/** Which ingredient sheet is open: none, a new ingredient or the draft with that key. */
private sealed interface IngredientSheetState {
    data object None : IngredientSheetState
    data object Add : IngredientSheetState
    data class Edit(val draft: IngredientDraft) : IngredientSheetState
}

/** The pages of the editor, in order. */
private enum class EditorStep { DETAILS, INGREDIENTS, STEPS }

/**
 * Creates a recipe ([recipeId] 0) or edits one, in three pages: its name and how long it takes,
 * its ingredients, and how it is made step by step. Ingredients are picked among the existing
 * items or created from here, with their quantity, unit, category and supermarkets. It can be
 * saved from any page once it has a name. Saving an edited recipe that is planned from today on
 * asks first whether to keep it in the diet. Closes through [onBackClick] once saved. A new
 * recipe starts filled in with [draft], the recipe the assistant read, to review it before saving.
 */
@Composable
fun RecipeEditorScreen(
    recipeId: Long,
    onBackClick: () -> Unit,
    draft: RecipeDraft? = null,
    viewModel: RecipeEditorViewModel = koinViewModel(parameters = { parametersOf(*listOfNotNull(recipeId, draft).toTypedArray()) })
) {
    val uiState by viewModel.uiState.collectAsState()
    var sheetState by remember { mutableStateOf<IngredientSheetState>(IngredientSheetState.None) }
    val colors = MaterialTheme.colorScheme
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceContainerLowest,
        unfocusedContainerColor = colors.surfaceContainerLowest
    )

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onBackClick()
    }

    var page by rememberSaveable { mutableStateOf(EditorStep.DETAILS) }
    // The steps being written, one field each; read from the instructions once the recipe loads.
    val steps = remember(uiState.isLoaded) {
        mutableStateListOf<String>().apply { addAll(cookingSteps(uiState.instructions).ifEmpty { listOf("") }) }
    }
    val onStepsChange = { viewModel.onInstructionsChange(steps.filter { it.isNotBlank() }.joinToString("\n")) }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            WizardButtons(
                page = page,
                canSave = uiState.canSave,
                onBack = { page = EditorStep.entries[page.ordinal - 1] },
                onNext = { page = EditorStep.entries[page.ordinal + 1] },
                onSave = viewModel::save
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onClick = onBackClick, colors = headerButtonColors(), shape = HeaderButtonShape) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.close))
                }
                Text(
                    stringResource(if (uiState.isNew) Res.string.create_recipe_title else Res.string.edit_recipe_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                if (page != EditorStep.STEPS) {
                    TextButton(onClick = viewModel::save, enabled = uiState.canSave) {
                        Text(stringResource(Res.string.save), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            WizardStepper(page) { page = it }
            if (!uiState.isLoaded) return@Column

            when (page) {
                EditorStep.DETAILS -> {
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = viewModel::onNameChange,
                        label = { Text(stringResource(Res.string.recipe_name_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        textStyle = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.prepMinutes,
                        onValueChange = viewModel::onPrepMinutesChange,
                        label = { Text(stringResource(Res.string.prep_time_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ServingsStepper(
                        servings = uiState.servings,
                        onChange = viewModel::onServingsChange,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }

                EditorStep.INGREDIENTS -> {
                    SectionLabel(
                        text = stringResource(Res.string.ingredients_title),
                        trailing = pluralStringResource(Res.plurals.ingredient_count, uiState.ingredients.size, uiState.ingredients.size)
                    )
                    val categoryNames = uiState.categories.associate { it.id to it.name }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.ingredients.forEach { draft ->
                            val quantity = pluralStringResource(draft.unit.quantityPluralsRes(), draft.quantity, draft.quantity)
                            val categoryName = draft.categoryId?.let(categoryNames::get)
                            ListRow(
                                title = draft.name,
                                shape = CardShape,
                                showDivider = false,
                                onClick = { sheetState = IngredientSheetState.Edit(draft) },
                                meta = if (categoryName != null) stringResource(Res.string.item_quantity_category, quantity, categoryName) else quantity,
                                leading = { RowIcon(Icons.Outlined.Sell, colors.secondaryContainer, colors.onSecondaryContainer) },
                                tags = if (draft.itemId == null) {
                                    { Tag(stringResource(Res.string.new_item_tag), Icons.Outlined.AutoAwesome, colors.tertiaryContainer, colors.onTertiaryContainer) }
                                } else {
                                    null
                                },
                                trailing = {
                                    IconButton(onClick = { viewModel.removeIngredient(draft.key) }) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = stringResource(Res.string.remove_ingredient),
                                            tint = colors.onSurfaceVariant
                                        )
                                    }
                                }
                            )
                            // One question at a time, skipping items other ingredients already are.
                            val suggestion = draft.suggestedItemIds
                                .filter { id -> uiState.ingredients.none { it.itemId == id } }
                                .firstNotNullOfOrNull { id -> uiState.items.firstOrNull { it.id == id } }
                            if (draft.itemId == null && suggestion != null) {
                                SuggestionQuestion(
                                    ingredientName = draft.name,
                                    itemName = suggestion.name,
                                    onYes = { viewModel.acceptSuggestion(draft.key, suggestion.id) },
                                    onNo = { viewModel.rejectSuggestion(draft.key, suggestion.id) }
                                )
                            }
                        }
                    }
                    DashedAddButton(stringResource(Res.string.add_ingredient)) { sheetState = IngredientSheetState.Add }
                }

                EditorStep.STEPS -> {
                    Text(
                        stringResource(Res.string.recipe_steps_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    steps.forEachIndexed { index, text ->
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = (index + 1).toString().padStart(2, '0'),
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.primary,
                                modifier = Modifier.padding(top = 18.dp).width(24.dp)
                            )
                            OutlinedTextField(
                                value = text,
                                onValueChange = {
                                    steps[index] = it
                                    onStepsChange()
                                },
                                placeholder = { Text(stringResource(Res.string.step_number, index + 1)) },
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            if (steps.size > 1) {
                                IconButton(
                                    onClick = {
                                        steps.removeAt(index)
                                        onStepsChange()
                                    },
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(Res.string.remove_step, index + 1),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    DashedAddButton(stringResource(Res.string.add_step)) { steps.add("") }
                }
            }
        }
    }

    uiState.planQuestion?.let { plan ->
        val message = listOfNotNull(
            if (plan.days > 0) pluralStringResource(Res.plurals.recipe_planned_days, plan.days, plan.days) else null,
            if (plan.repeatsWeekly) stringResource(Res.string.recipe_planned_weekly) else null,
            stringResource(Res.string.recipe_planned_question)
        ).joinToString(" ")
        AlertDialog(
            onDismissRequest = viewModel::dismissPlanQuestion,
            icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
            title = { Text(stringResource(Res.string.recipe_planned_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.answerPlanQuestion(removeFromPlan = false) }) {
                    Text(stringResource(Res.string.keep_in_diet))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.answerPlanQuestion(removeFromPlan = true) }) {
                    Text(stringResource(Res.string.remove_from_diet))
                }
            }
        )
    }

    when (val state = sheetState) {
        is IngredientSheetState.None -> Unit

        is IngredientSheetState.Add -> ItemSheet(
            title = stringResource(Res.string.add_ingredient_title),
            categories = uiState.categories,
            supermarkets = uiState.supermarkets,
            suggestions = uiState.items,
            keepExistingItemDetails = true,
            onConfirm = { input ->
                viewModel.saveIngredient(null, input)
                sheetState = IngredientSheetState.None
            },
            onDismiss = { sheetState = IngredientSheetState.None }
        )

        is IngredientSheetState.Edit -> ItemSheet(
            title = stringResource(Res.string.edit_ingredient_title),
            initialName = state.draft.name,
            initialQuantity = state.draft.quantity.toString(),
            initialUnit = state.draft.unit,
            categories = uiState.categories,
            initialCategoryId = state.draft.categoryId,
            supermarkets = uiState.supermarkets,
            initialSupermarketIds = state.draft.supermarketIds,
            suggestions = uiState.items,
            keepExistingItemDetails = true,
            onConfirm = { input ->
                viewModel.saveIngredient(state.draft.key, input)
                sheetState = IngredientSheetState.None
            },
            onDismiss = { sheetState = IngredientSheetState.None }
        )
    }
}

/** Asks whether the new ingredient [ingredientName] is really the existing item [itemName]. */
@Composable
private fun SuggestionQuestion(ingredientName: String, itemName: String, onYes: () -> Unit, onNo: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp)
    ) {
        Text(
            stringResource(Res.string.ingredient_suggestion_question, ingredientName, itemName),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onYes) { Text(stringResource(Res.string.ingredient_suggestion_yes), fontWeight = FontWeight.ExtraBold) }
        TextButton(onClick = onNo) { Text(stringResource(Res.string.ingredient_suggestion_no)) }
    }
}

/** The three pages as numbered steps joined by lines; done ones show a check. Tapping one goes there. */
@Composable
private fun WizardStepper(page: EditorStep, onSelect: (EditorStep) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val labels = listOf(
        stringResource(Res.string.wizard_details),
        stringResource(Res.string.ingredients_title),
        stringResource(Res.string.wizard_steps)
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditorStep.entries.forEach { step ->
            val done = step < page
            val current = step == page
            val description = stringResource(Res.string.wizard_step_description, step.ordinal + 1, EditorStep.entries.size, labels[step.ordinal])
            if (step.ordinal > 0) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(if (step <= page) colors.primary else colors.surfaceContainerHigh)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Tab) { onSelect(step) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = description
                        selected = current
                    }
                    .padding(4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> colors.primary
                                current -> colors.onSurface
                                else -> colors.surfaceContainerHigh
                            }
                        )
                ) {
                    if (done) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                    } else {
                        Text(
                            (step.ordinal + 1).toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (current) colors.background else colors.onSurfaceVariant
                        )
                    }
                }
                if (current) {
                    Text(labels[step.ordinal], style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/** Back and next between the pages; on the last one, save. */
@Composable
private fun WizardButtons(page: EditorStep, canSave: Boolean, onBack: () -> Unit, onNext: () -> Unit, onSave: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .navigationBarsPadding()
            .imePadding()
            .padding(start = ScreenPadding, end = ScreenPadding, top = 8.dp, bottom = 16.dp)
            .fillMaxWidth()
    ) {
        if (page != EditorStep.DETAILS) {
            Button(
                onClick = onBack,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerLowest, contentColor = colors.onSurface),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
            ) { Text(stringResource(Res.string.back), fontWeight = FontWeight.ExtraBold) }
        }
        val last = page == EditorStep.STEPS
        Button(
            onClick = if (last) onSave else onNext,
            enabled = !last || canSave,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            modifier = Modifier
                .weight(2f)
                .height(56.dp)
        ) {
            Text(stringResource(if (last) Res.string.save_recipe else Res.string.next), fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** An outlined, dashed-looking button that adds one more row (an ingredient, a step). */
@Composable
private fun DashedAddButton(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, colors.surfaceContainerHigh),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
            Text(label, fontWeight = FontWeight.Bold, color = colors.primary, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
