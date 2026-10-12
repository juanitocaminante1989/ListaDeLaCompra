package com.example.listadelacompra.presentation.recipedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.ListSelector
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SectionHeader
import com.example.listadelacompra.presentation.common.StatusChip
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.dayLongName
import com.example.listadelacompra.presentation.common.everyDayName
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.rememberTextReader
import com.example.listadelacompra.presentation.common.recipeMeta
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.recipedetail.components.AddToListSheet
import com.example.listadelacompra.presentation.recipedetail.components.IngredientSheet
import com.example.listadelacompra.presentation.recipedetail.components.PlanRecipeSheet
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ScreenPadding = 20.dp

private enum class RecipeSheet { NONE, ADD_TO_LIST, PLAN, CONFIRM_DELETE }

/**
 * A recipe: when it is planned this week, its ingredients compared with a shopping list, and how
 * it is made. From here its missing ingredients are added to a list and it is planned in the diet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailScreen(
    recipeId: Long,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    viewModel: RecipeDetailViewModel = koinViewModel(parameters = { parametersOf(recipeId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    val planWeek by viewModel.planWeek.collectAsState()
    var sheet by remember { mutableStateOf(RecipeSheet.NONE) }
    // The ingredient whose bought state is being changed, by item id.
    var markingItemId by remember { mutableStateOf<Long?>(null) }
    val colors = MaterialTheme.colorScheme
    val textReader = rememberTextReader()

    val recipeGone = uiState.isLoaded && uiState.recipe == null
    LaunchedEffect(recipeGone) {
        if (recipeGone) onBackClick()
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            // Only shown when something is missing; having every ingredient needs no notice.
            val list = uiState.referenceList
            if (list != null && uiState.missingCount > 0) {
                AddToListBar(
                    missingCount = uiState.missingCount,
                    listName = list.name,
                    onClick = { sheet = RecipeSheet.ADD_TO_LIST }
                )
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackButton(onBackClick)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onEditClick(recipeId) }, colors = headerButtonColors()) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.edit_recipe))
                }
                IconButton(onClick = { sheet = RecipeSheet.CONFIRM_DELETE }, colors = headerButtonColors()) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.delete_recipe))
                }
                Surface(
                    onClick = { sheet = RecipeSheet.PLAN },
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surfaceContainer,
                    contentColor = colors.onSurface,
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(stringResource(Res.string.plan_recipe), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            val recipe = uiState.recipe ?: return@Column
            ScreenTitle(title = recipe.name, subtitle = recipeMeta(recipe))

            if (uiState.plannedEntries.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.plannedEntries.forEach { entry ->
                        Tag(
                            stringResource(
                                Res.string.planned_on,
                                if (entry.isRecurring) everyDayName(entry.date) else dayLongName(entry.date),
                                stringResource(entry.meal.labelRes())
                            ),
                            if (entry.isRecurring) Icons.Filled.Repeat else Icons.Outlined.CalendarMonth,
                            colors.primaryContainer,
                            colors.onPrimaryContainer
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(stringResource(Res.string.ingredients_title), modifier = Modifier.weight(1f))
                    val list = uiState.referenceList
                    if (list != null && recipe.ingredients.isNotEmpty()) {
                        ListSelector(
                            lists = uiState.lists,
                            selected = list,
                            onSelect = viewModel::selectReferenceList,
                            label = stringResource(Res.string.list_label, list.name)
                        )
                    }
                }
                if (uiState.referenceList == null && recipe.ingredients.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.no_lists_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                if (recipe.ingredients.isEmpty()) {
                    MutedCard(stringResource(Res.string.no_ingredients))
                }
                Column {
                    uiState.lines.forEachIndexed { index, line ->
                        val ingredient = line.ingredient
                        val bought = line.status == IngredientStatus.BOUGHT
                        ListRow(
                            title = ingredient.name,
                            shape = cardShape(index, uiState.lines.size),
                            showDivider = index > 0,
                            // Without a list there is nowhere to mark it as bought.
                            onClick = if (uiState.referenceList != null) ({ markingItemId = ingredient.itemId }) else null,
                            meta = pluralStringResource(ingredient.unit.quantityPluralsRes(), ingredient.quantity, ingredient.quantity),
                            done = bought,
                            leading = {
                                if (line.status == IngredientStatus.MISSING) {
                                    RowIcon(Icons.Outlined.Sell, colors.secondaryContainer, colors.onSecondaryContainer)
                                } else {
                                    RowIcon(Icons.Outlined.Sell, colors.surfaceContainer, colors.onSurfaceVariant)
                                }
                            },
                            trailing = if (uiState.referenceList != null) {
                                { Box(modifier = Modifier.padding(end = 12.dp)) { StatusChip(line.status) } }
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(stringResource(Res.string.preparation_title), modifier = Modifier.weight(1f))
                    if (recipe.instructions.isNotBlank()) {
                        IconButton(
                            onClick = { if (textReader.isSpeaking) textReader.stop() else textReader.speak(recipe.instructions) },
                            colors = headerButtonColors()
                        ) {
                            if (textReader.isSpeaking) {
                                Icon(Icons.Filled.Stop, contentDescription = stringResource(Res.string.stop_reading_instructions))
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = stringResource(Res.string.read_instructions))
                            }
                        }
                    }
                }
                if (recipe.instructions.isBlank()) {
                    MutedCard(stringResource(Res.string.no_instructions))
                } else {
                    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = recipe.instructions,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }

    val recipe = uiState.recipe ?: return

    val markingId = markingItemId
    if (markingId != null) {
        // Looked up on every update so the sheet shows the current status, and closes if it goes away.
        val line = uiState.lines.firstOrNull { it.ingredient.itemId == markingId }
        val list = uiState.referenceList
        if (line == null || list == null) {
            LaunchedEffect(Unit) { markingItemId = null }
        } else {
            IngredientSheet(
                line = line,
                listName = list.name,
                onConfirm = { bought ->
                    viewModel.setBought(markingId, bought)
                    markingItemId = null
                },
                onDismiss = { markingItemId = null }
            )
        }
    }

    when (sheet) {
        RecipeSheet.NONE -> Unit

        RecipeSheet.ADD_TO_LIST -> {
            val list = uiState.referenceList
            if (list == null) {
                LaunchedEffect(Unit) { sheet = RecipeSheet.NONE }
            } else {
                AddToListSheet(
                    recipeName = recipe.name,
                    ingredients = recipe.ingredients,
                    lists = uiState.lists,
                    initialListId = list.id,
                    missingIn = uiState::missingIn,
                    onConfirm = { listId, itemIds ->
                        viewModel.addToList(listId, itemIds)
                        sheet = RecipeSheet.NONE
                    },
                    onDismiss = { sheet = RecipeSheet.NONE }
                )
            }
        }

        RecipeSheet.PLAN -> PlanRecipeSheet(
            planWeek = planWeek,
            initialWeekStart = viewModel.thisWeekStart,
            // The meal it is planned for first this week, so its days come marked.
            initialMeal = uiState.plannedEntries.minByOrNull { it.date }?.meal ?: MealType.LUNCH,
            onWeekChange = viewModel::showPlanWeek,
            onConfirm = { added, repeatWeekly, removed ->
                viewModel.updatePlan(added, repeatWeekly, removed)
                sheet = RecipeSheet.NONE
            },
            onDismiss = { sheet = RecipeSheet.NONE }
        )

        RecipeSheet.CONFIRM_DELETE -> ConfirmSheet(
            title = stringResource(Res.string.delete_recipe_title),
            message = stringResource(Res.string.delete_recipe_message, recipe.name),
            onConfirm = {
                viewModel.delete()
                sheet = RecipeSheet.NONE
            },
            onDismiss = { sheet = RecipeSheet.NONE }
        )
    }
}

/** How many ingredients the reference list is missing and the button to add them to a list. */
@Composable
private fun AddToListBar(missingCount: Int, listName: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.background) {
        Column {
            HorizontalDivider(color = colors.surfaceContainer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = ScreenPadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = pluralStringResource(Res.plurals.missing_ingredients_footer, missingCount, missingCount),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(Res.string.in_list_name, listName),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Button(onClick = onClick, modifier = Modifier.height(52.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.add_to_list), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun MutedCard(text: String) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
