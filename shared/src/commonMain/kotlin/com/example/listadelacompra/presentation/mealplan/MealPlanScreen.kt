package com.example.listadelacompra.presentation.mealplan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.dayLongName
import com.example.listadelacompra.presentation.common.dayShortName
import com.example.listadelacompra.presentation.common.everyDayName
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.weekRangeText
import com.example.listadelacompra.presentation.mealplan.components.AddRecipesSheet
import com.example.listadelacompra.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.MealPlanEntry

private val ScreenPadding = 20.dp

/**
 * The weekly diet as an agenda: every day of the week with its recipes by meal, today highlighted,
 * and how much the week's recipes need from the reference list. Each day has its own add button;
 * the create button of the screen hosting the tabs ([creating]) adds to the selected day (today
 * by default).
 */
@Composable
fun MealPlanTab(
    onMenuClick: () -> Unit,
    creating: Boolean,
    onCreatingHandled: () -> Unit,
    onRecipeClick: (Long) -> Unit,
    onCreateRecipe: () -> Unit,
    onMissingClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MealPlanViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    // The meal the add sheet opens on, or null while it is closed.
    var addingMeal by remember { mutableStateOf<MealType?>(null) }

    LaunchedEffect(creating) {
        if (creating) {
            addingMeal = MealType.LUNCH
            onCreatingHandled()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MenuButton(onMenuClick)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.tab_meal_plan),
                            fontSize = 28.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = weekRangeText(uiState.weekStart),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    WeekNavigation(
                        isCurrentWeek = uiState.isCurrentWeek,
                        onPrevious = viewModel::previousWeek,
                        onCurrent = viewModel::currentWeek,
                        onNext = viewModel::nextWeek
                    )
                }
                SummaryTiles(uiState) { onMissingClick(uiState.weekStart) }
            }
        }
        items(uiState.agenda, key = { it.date.toString() }) { day ->
            AgendaDay(
                day = day,
                onRecipeClick = onRecipeClick,
                onAdd = { meal ->
                    viewModel.selectDate(day.date)
                    addingMeal = meal
                },
                onRemove = viewModel::removeEntry,
                onStopRepeating = viewModel::stopRepeating
            )
        }
    }

    val meal = addingMeal
    if (meal != null) {
        AddRecipesSheet(
            date = uiState.selectedDate,
            recipes = uiState.recipes,
            plannedDates = uiState.plannedDates,
            initialMeal = meal,
            onConfirm = { chosenMeal, recipeIds, repeatWeekly ->
                viewModel.addRecipes(chosenMeal, recipeIds, repeatWeekly)
                addingMeal = null
            },
            onCreateRecipe = {
                addingMeal = null
                onCreateRecipe()
            },
            onDismiss = { addingMeal = null }
        )
    }
}

/**
 * Two tiles over the agenda: how many recipes the week has, and how many ingredients they still
 * need from the reference list, which opens the breakdown.
 */
@Composable
private fun SummaryTiles(uiState: MealPlanUiState, onMissingClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SummaryTile(
            value = uiState.plannedCount.toString(),
            label = pluralStringResource(Res.plurals.recipes_label, uiState.plannedCount, uiState.plannedCount),
            container = colors.surfaceContainerLowest,
            valueColor = colors.onSurface,
            labelColor = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (uiState.referenceList != null && uiState.plannedCount > 0) {
            val missing = uiState.missingCount
            SummaryTile(
                value = missing.toString(),
                label = if (missing > 0) {
                    pluralStringResource(Res.plurals.missing_ingredients_label, missing, missing)
                } else {
                    stringResource(Res.string.have_everything_short)
                },
                container = if (missing > 0) colors.secondaryContainer else colors.primaryContainer,
                valueColor = if (missing > 0) colors.secondary else colors.primary,
                labelColor = if (missing > 0) colors.onSecondaryContainer else colors.onPrimaryContainer,
                onClick = onMissingClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryTile(
    value: String,
    label: String,
    container: Color,
    valueColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = labelColor, modifier = Modifier.weight(1f, fill = false))
                if (onClick != null) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = labelColor, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = container, modifier = modifier, content = content)
    } else {
        Surface(shape = RoundedCornerShape(20.dp), color = container, modifier = modifier, content = content)
    }
}

/**
 * One day of the agenda: its name and number on the left (today filled with the primary color,
 * past days faded) and its recipes by meal on the right, ending with the button to add more.
 */
@Composable
private fun AgendaDay(
    day: DayPlan,
    onRecipeClick: (Long) -> Unit,
    onAdd: (MealType) -> Unit,
    onRemove: (MealPlanEntry) -> Unit,
    onStopRepeating: (MealPlanEntry) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (day.isPast) 0.6f else 1f)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (day.isToday) colors.primary else Color.Transparent,
            contentColor = if (day.isToday) colors.onPrimary else colors.onSurface,
            modifier = Modifier
                .width(52.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = if (day.isToday) stringResource(Res.string.today_short) else dayShortName(day.date).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day.isToday) colors.onPrimary else colors.onSurfaceVariant
                )
                Text(day.date.day.toString(), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            day.sections.forEach { section ->
                section.recipes.forEach { planned ->
                    PlannedRow(
                        planned = planned,
                        meal = section.meal,
                        onClick = { onRecipeClick(planned.recipe.id) },
                        onRemove = { onRemove(planned.entry) },
                        onStopRepeating = { onStopRepeating(planned.entry) }
                    )
                }
            }
            if (day.sections.isEmpty()) {
                Text(
                    text = stringResource(Res.string.day_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
            // Offers the first meal of the day still without recipes.
            val nextMeal = MealType.entries.firstOrNull { meal -> day.sections.none { it.meal == meal } } ?: MealType.DINNER
            AddToDayButton(day.date, onClick = { onAdd(nextMeal) })
        }
    }
}

/** A planned recipe: its meal, name, a dot when ingredients are missing and a mark when it repeats. */
@Composable
private fun PlannedRow(planned: PlannedRecipe, meal: MealType, onClick: () -> Unit, onRemove: () -> Unit, onStopRepeating: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(start = 12.dp)
        ) {
            Text(
                text = stringResource(meal.labelRes()).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.width(64.dp)
            )
            Text(
                text = planned.recipe.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (planned.entry.isRecurring) {
                Icon(
                    Icons.Filled.Repeat,
                    contentDescription = everyDayName(planned.entry.date),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            val missing = planned.notBoughtCount
            if (missing != null && missing > 0) {
                val description = pluralStringResource(Res.plurals.missing_count_short, missing, missing)
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.secondary)
                        .semantics { contentDescription = description }
                )
            }
            PlannedRecipeMenu(
                isRecurring = planned.entry.isRecurring,
                onSeeRecipe = onClick,
                onRemove = onRemove,
                onStopRepeating = onStopRepeating
            )
        }
    }
}

@Composable
private fun AddToDayButton(date: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(Res.string.add_recipe_to_date, dayLongName(date))
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, colors.surfaceContainerHigh),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = description }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .heightIn(min = 44.dp)
                .padding(horizontal = 12.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(stringResource(Res.string.add_short), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        }
    }
}

/** Arrows to move between weeks, around a button back to the current one when away from it. */
@Composable
private fun WeekNavigation(isCurrentWeek: Boolean, onPrevious: () -> Unit, onCurrent: () -> Unit, onNext: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, colors = headerButtonColors(), shape = HeaderButtonShape) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(Res.string.previous_week))
        }
        // Only away from the current week is there somewhere to go back to.
        if (!isCurrentWeek) {
            Surface(
                onClick = onCurrent,
                shape = HeaderButtonShape,
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
                modifier = Modifier.height(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(stringResource(Res.string.this_week), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        IconButton(onClick = onNext, colors = headerButtonColors(), shape = HeaderButtonShape) {
            Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(Res.string.next_week))
        }
    }
}

/**
 * The ⋮ button of a planned recipe: open it or take it out of the day. A recurring one can be
 * taken out of this day only or stop repeating from this week on.
 */
@Composable
private fun PlannedRecipeMenu(isRecurring: Boolean, onSeeRecipe: () -> Unit, onRemove: () -> Unit, onStopRepeating: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = stringResource(Res.string.more_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.see_recipe)) },
                leadingIcon = { Icon(Icons.Outlined.Restaurant, contentDescription = null) },
                onClick = {
                    expanded = false
                    onSeeRecipe()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (isRecurring) Res.string.remove_only_this_day else Res.string.remove_from_day)) },
                leadingIcon = { Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = null) },
                onClick = {
                    expanded = false
                    onRemove()
                }
            )
            if (isRecurring) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.stop_repeating)) },
                    leadingIcon = { Icon(Icons.Filled.RepeatOne, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onStopRepeating()
                    }
                )
            }
        }
    }
}
