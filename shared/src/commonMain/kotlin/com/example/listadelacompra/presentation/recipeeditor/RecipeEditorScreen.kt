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
import androidx.compose.material3.FilledTonalButton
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
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SectionHeader
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ScreenPadding = 20.dp

/** Which ingredient sheet is open: none, a new ingredient or the draft with that key. */
private sealed interface IngredientSheetState {
    data object None : IngredientSheetState
    data object Add : IngredientSheetState
    data class Edit(val draft: IngredientDraft) : IngredientSheetState
}

/**
 * Creates a recipe ([recipeId] 0) or edits one: its name, how long it takes, its ingredients and
 * how it is made. Ingredients are picked among the existing items or created from here, with their
 * quantity, unit, category and supermarkets. Saving an edited recipe that is planned from today
 * on asks first whether to keep it in the diet. Closes through [onBackClick] once saved.
 */
@Composable
fun RecipeEditorScreen(
    recipeId: Long,
    onBackClick: () -> Unit,
    viewModel: RecipeEditorViewModel = koinViewModel(parameters = { parametersOf(recipeId) })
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

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            Surface(color = colors.background) {
                Button(
                    onClick = viewModel::save,
                    enabled = uiState.canSave,
                    colors = ButtonDefaults.buttonColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = ScreenPadding, vertical = 12.dp)
                        .height(52.dp)
                ) { Text(stringResource(Res.string.save_recipe)) }
            }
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
            BackButton(onBackClick)
            ScreenTitle(stringResource(if (uiState.isNew) Res.string.create_recipe_title else Res.string.edit_recipe_title))
            if (!uiState.isLoaded) return@Column

            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(Res.string.recipe_name_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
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

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionHeader(
                    title = stringResource(Res.string.ingredients_title),
                    trailing = pluralStringResource(Res.plurals.ingredient_count, uiState.ingredients.size, uiState.ingredients.size)
                )
                val categoryNames = uiState.categories.associate { it.id to it.name }
                Column {
                    uiState.ingredients.forEachIndexed { index, draft ->
                        val quantity = pluralStringResource(draft.unit.quantityPluralsRes(), draft.quantity, draft.quantity)
                        val categoryName = draft.categoryId?.let(categoryNames::get)
                        ListRow(
                            title = draft.name,
                            shape = cardShape(index, uiState.ingredients.size),
                            showDivider = index > 0,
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
                    }
                }
                FilledTonalButton(
                    onClick = { sheetState = IngredientSheetState.Add },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.surfaceContainer,
                        contentColor = colors.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.add_ingredient), modifier = Modifier.padding(start = 8.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionHeader(title = stringResource(Res.string.instructions_hint))
                OutlinedTextField(
                    value = uiState.instructions,
                    onValueChange = viewModel::onInstructionsChange,
                    placeholder = { Text(stringResource(Res.string.instructions_placeholder)) },
                    minLines = 8,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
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
