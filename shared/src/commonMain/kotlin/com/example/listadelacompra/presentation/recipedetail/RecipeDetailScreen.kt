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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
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
import com.example.listadelacompra.presentation.common.StatusChip
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.dayLongName
import com.example.listadelacompra.presentation.common.everyDayName
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.rememberTextReader
import com.example.listadelacompra.presentation.common.ShareFormat
import com.example.listadelacompra.presentation.common.ShareFormatSheet
import com.example.listadelacompra.presentation.common.rememberTextSharer
import com.example.listadelacompra.presentation.common.appLinkShareText
import com.example.listadelacompra.presentation.common.recipeShareText
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.common.recipeMeta
import com.example.listadelacompra.presentation.common.quantityText
import com.example.listadelacompra.presentation.common.ServingsStepper
import com.example.listadelacompra.presentation.recipedetail.components.AddToListSheet
import com.example.listadelacompra.presentation.recipedetail.components.IngredientSheet
import com.example.listadelacompra.presentation.recipedetail.components.PlanRecipeSheet
import com.example.listadelacompra.presentation.recipedetail.components.RecipeNutritionCard
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.SegmentedTabs
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ButtonDefaults

private val ScreenPadding = 20.dp

/** Which sheet or dialog the recipe detail has open, if any. */
private enum class RecipeSheet { NONE, ADD_TO_LIST, PLAN, CONFIRM_DELETE, SHARE }

/**
 * A recipe in two tabs. Ingredients: when it is planned this week, its ingredients compared with
 * a shopping list and how it is made; from here its missing ingredients are added to a list and it
 * is planned in the diet. Cook: the preparation one step at a time, in large type, with the
 * ingredients each step mentions and the step read aloud on request.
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
    val shareText = rememberTextSharer()
    // Shared once the sheet to choose the format is gone.
    var pendingShare by remember { mutableStateOf<ShareFormat?>(null) }
    var cooking by rememberSaveable { mutableStateOf(false) }
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val steps = remember(uiState.recipe?.instructions) { cookingSteps(uiState.recipe?.instructions.orEmpty()) }
    // A step that no longer exists after an edit falls back to the last one.
    val step = stepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))

    val recipeGone = uiState.isLoaded && uiState.recipe == null
    LaunchedEffect(recipeGone) {
        if (recipeGone) onBackClick()
    }

    // Every ingredient is shared, bought or not, along with the steps.
    LaunchedEffect(pendingShare) {
        val recipe = uiState.recipe
        when (pendingShare) {
            ShareFormat.TEXT -> if (recipe != null) {
                val minutes = recipe.prepMinutes
                shareText(
                    recipeShareText(
                        recipe = recipe,
                        prepTime = minutes?.let { getPluralString(Res.plurals.minutes_short, it, it) },
                        // The quantities shared are the recipe's own, so it says who they are for.
                        servings = recipe.servings.takeIf { recipe.ingredients.isNotEmpty() }
                            ?.let { getPluralString(Res.plurals.servings_for, it, it) },
                        ingredientsTitle = getString(Res.string.ingredients_title),
                        stepsTitle = getString(Res.string.preparation_title)
                    ) { unit, quantity -> getPluralString(unit.quantityPluralsRes(), quantity, quantity) }
                )
            }
            ShareFormat.APP_LINK -> if (recipe != null) shareText(appLinkShareText(recipe.name, viewModel.shareLink(recipe)))
            null -> return@LaunchedEffect
        }
        pendingShare = null
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            val list = uiState.referenceList
            if (cooking && steps.isNotEmpty()) {
                StepButtons(
                    isFirst = step == 0,
                    isLast = step == steps.lastIndex,
                    onPrevious = {
                        textReader.stop()
                        stepIndex = step - 1
                    },
                    onNext = {
                        textReader.stop()
                        if (step == steps.lastIndex) {
                            cooking = false
                            stepIndex = 0
                        } else {
                            stepIndex = step + 1
                        }
                    }
                )
            } else if (!cooking && list != null && uiState.missingCount > 0) {
                // Only shown when something is missing; having every ingredient needs no notice.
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
                IconButton(
                    onClick = { if (uiState.recipe != null) sheet = RecipeSheet.SHARE },
                    colors = headerButtonColors(),
                    shape = HeaderButtonShape
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(Res.string.share_recipe))
                }
                IconButton(onClick = { onEditClick(recipeId) }, colors = headerButtonColors(), shape = HeaderButtonShape) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.edit_recipe))
                }
                IconButton(onClick = { sheet = RecipeSheet.CONFIRM_DELETE }, colors = headerButtonColors(), shape = HeaderButtonShape) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.delete_recipe))
                }
                Surface(
                    onClick = { sheet = RecipeSheet.PLAN },
                    shape = HeaderButtonShape,
                    color = colors.primary,
                    contentColor = colors.onPrimary,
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
            SegmentedTabs(
                labels = listOf(
                    stringResource(Res.string.tab_ingredients_count, recipe.ingredients.size),
                    stringResource(Res.string.tab_cook)
                ),
                selectedIndex = if (cooking) 1 else 0,
                onSelect = {
                    textReader.stop()
                    cooking = it == 1
                }
            )

            if (cooking) {
                CookingStep(
                    steps = steps,
                    index = step,
                    lines = uiState.lines,
                    isSpeaking = textReader.isSpeaking,
                    onReadClick = { if (textReader.isSpeaking) textReader.stop() else textReader.speak(steps[step]) }
                )
                return@Column
            }

            if (recipe.listId == null) {
                CreateListCard(onClick = viewModel::createList)
            }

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

            if (recipe.ingredients.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ServingsStepper(servings = uiState.servings, onChange = viewModel::setServings)
                    if (uiState.servings != recipe.servings) {
                        Text(
                            text = pluralStringResource(Res.plurals.recipe_written_for, recipe.servings, recipe.servings),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(stringResource(Res.string.ingredients_title), modifier = Modifier.weight(1f))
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.lines.forEach { line ->
                        val ingredient = line.ingredient
                        val bought = line.status == IngredientStatus.BOUGHT
                        ListRow(
                            title = ingredient.name,
                            shape = CardShape,
                            showDivider = false,
                            // Without a list there is nowhere to mark it as bought.
                            onClick = if (uiState.referenceList != null) ({ markingItemId = ingredient.itemId }) else null,
                            meta = quantityText(ingredient.unit, line.quantity),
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

            val nutrition = uiState.nutrition
            if (nutrition != null && recipe.ingredients.isNotEmpty()) {
                RecipeNutritionCard(nutrition)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(stringResource(Res.string.preparation_title), modifier = Modifier.weight(1f))
                    if (recipe.instructions.isNotBlank()) {
                        IconButton(
                            onClick = { if (textReader.isSpeaking) textReader.stop() else textReader.speak(recipe.instructions) },
                            colors = headerButtonColors(),
                            shape = HeaderButtonShape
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
                    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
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
                    ingredients = uiState.toBuy,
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

        RecipeSheet.SHARE -> ShareFormatSheet(
            title = stringResource(Res.string.share_recipe),
            onSelect = { pendingShare = it },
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
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        shadowElevation = 12.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = pluralStringResource(Res.plurals.missing_ingredients_footer, missingCount, missingCount),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = stringResource(Res.string.in_list_name, listName),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.add_to_list), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Tells that the recipe has no shopping list and offers to create it with its ingredients. */
@Composable
private fun CreateListCard(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RowIcon(Icons.Outlined.ShoppingCart, colors.secondaryContainer, colors.onSecondaryContainer)
            Text(
                text = stringResource(Res.string.recipe_without_list),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.height(44.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.create_recipe_list), fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/**
 * One step of the preparation in large type: the progress through the steps, the step itself, the
 * ingredients it mentions (with their status in the list) and the button to read it aloud.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CookingStep(steps: List<String>, index: Int, lines: List<IngredientLine>, isSpeaking: Boolean, onReadClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    if (steps.isEmpty()) {
        MutedCard(stringResource(Res.string.no_instructions))
        return
    }
    val step = steps[index]
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
            steps.indices.forEach { i ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (i <= index) colors.primary else colors.surfaceContainerHigh)
                )
            }
        }
        Text(
            text = stringResource(Res.string.step_of, index + 1, steps.size),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 13.sp,
            color = colors.primary
        )
        Text(text = step, fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
        val mentioned = stepIngredients(step, lines.map { it.ingredient })
        if (mentioned.isNotEmpty()) {
            SectionLabel(stringResource(Res.string.in_this_step))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mentioned.forEach { ingredient ->
                    val line = lines.firstOrNull { it.ingredient.itemId == ingredient.itemId }
                    val missing = line?.status == IngredientStatus.MISSING
                    val quantity = quantityText(ingredient.unit, line?.quantity ?: ingredient.quantity.toDouble())
                    Text(
                        text = "${ingredient.name} · $quantity",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (missing) colors.onSecondaryContainer else colors.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (missing) colors.secondaryContainer else colors.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Button(
            onClick = onReadClick,
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurface),
            modifier = Modifier
                .height(56.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            Icon(
                if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                stringResource(if (isSpeaking) Res.string.stop_reading_short else Res.string.read_step),
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

/** Big buttons to move through the steps; the last step's ends the cooking. */
@Composable
private fun StepButtons(isFirst: Boolean, isLast: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp, top = 8.dp)
            .fillMaxWidth()
    ) {
        Button(
            onClick = onPrevious,
            enabled = !isFirst,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceContainerLowest, contentColor = colors.onSurface),
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
        ) { Text(stringResource(Res.string.previous_step), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
        Button(
            onClick = onNext,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
            modifier = Modifier
                .weight(2f)
                .height(64.dp)
        ) {
            Text(
                stringResource(if (isLast) Res.string.finish_cooking else Res.string.next_step),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun MutedCard(text: String) {
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
