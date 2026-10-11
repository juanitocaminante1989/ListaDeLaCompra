package com.example.listadelacompra.presentation.mealplan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBasket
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.MissingTag
import com.example.listadelacompra.presentation.common.RecipeIcon
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SectionHeader
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.dayLongName
import com.example.listadelacompra.presentation.common.dayShortName
import com.example.listadelacompra.presentation.common.everyDayName
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.recipeMeta
import com.example.listadelacompra.presentation.common.weekRangeText
import com.example.listadelacompra.presentation.mealplan.components.AddRecipesSheet
import com.example.listadelacompra.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 20.dp

/**
 * The weekly diet: a strip with the days of the week, the recipes of the selected day by meal and
 * what the week's recipes need that isn't in the reference list. The create button of the screen
 * hosting the tabs ([creating]) opens the sheet to add recipes to the selected day.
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
    var addingRecipes by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(creating) {
        if (creating) {
            addingRecipes = true
            onCreatingHandled()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 96.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MenuButton(onMenuClick)
                    Spacer(Modifier.weight(1f))
                    WeekNavigation(
                        isCurrentWeek = uiState.isCurrentWeek,
                        onPrevious = viewModel::previousWeek,
                        onCurrent = viewModel::currentWeek,
                        onNext = viewModel::nextWeek
                    )
                }
                ScreenTitle(
                    title = stringResource(Res.string.meal_plan_title),
                    subtitle = stringResource(
                        Res.string.meal_plan_summary,
                        weekRangeText(uiState.weekStart),
                        pluralStringResource(Res.plurals.planned_recipe_count, uiState.plannedCount, uiState.plannedCount)
                    )
                )
                DayStrip(uiState.days, uiState.selectedDate, viewModel::selectDate)
                val list = uiState.referenceList
                if (list != null && uiState.plannedCount > 0) {
                    MissingCard(uiState.missingCount, list.name) { onMissingClick(uiState.weekStart) }
                }
            }
        }
        if (uiState.sections.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(Res.string.day_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp)
                )
            }
        }
        uiState.sections.forEach { section ->
            item(key = "meal-${section.meal}") {
                SectionHeader(
                    title = stringResource(section.meal.labelRes()),
                    trailing = pluralStringResource(Res.plurals.recipe_count, section.recipes.size, section.recipes.size),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            itemsIndexed(section.recipes, key = { _, planned -> "entry-${planned.entry.id}-${planned.entry.recurringId}" }) { index, planned ->
                ListRow(
                    title = planned.recipe.name,
                    shape = cardShape(index, section.recipes.size),
                    showDivider = index > 0,
                    onClick = { onRecipeClick(planned.recipe.id) },
                    meta = recipeMeta(planned.recipe),
                    leading = { RecipeIcon() },
                    tags = if ((planned.notBoughtCount != null && planned.recipe.ingredients.isNotEmpty()) || planned.entry.isRecurring) {
                        {
                            if (planned.entry.isRecurring) {
                                Tag(everyDayName(planned.entry.date), Icons.Filled.Repeat, colors.primaryContainer, colors.onPrimaryContainer)
                            }
                            MissingTag(planned.notBoughtCount, planned.recipe.ingredients.size)
                        }
                    } else {
                        null
                    },
                    trailing = {
                        PlannedRecipeMenu(
                            isRecurring = planned.entry.isRecurring,
                            onSeeRecipe = { onRecipeClick(planned.recipe.id) },
                            onRemove = { viewModel.removeEntry(planned.entry) },
                            onStopRepeating = { viewModel.stopRepeating(planned.entry) }
                        )
                    }
                )
            }
        }
    }

    if (addingRecipes) {
        AddRecipesSheet(
            date = uiState.selectedDate,
            recipes = uiState.recipes,
            plannedDates = uiState.plannedDates,
            onConfirm = { meal, recipeIds, repeatWeekly ->
                viewModel.addRecipes(meal, recipeIds, repeatWeekly)
                addingRecipes = false
            },
            onCreateRecipe = {
                addingRecipes = false
                onCreateRecipe()
            },
            onDismiss = { addingRecipes = false }
        )
    }
}

/** Arrows to move between weeks around a pill that goes back to the current one. */
@Composable
private fun WeekNavigation(isCurrentWeek: Boolean, onPrevious: () -> Unit, onCurrent: () -> Unit, onNext: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, colors = headerButtonColors()) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(Res.string.previous_week))
        }
        Surface(
            onClick = onCurrent,
            enabled = !isCurrentWeek,
            shape = RoundedCornerShape(24.dp),
            color = if (isCurrentWeek) colors.primaryContainer else colors.surfaceContainer,
            contentColor = if (isCurrentWeek) colors.onPrimaryContainer else colors.onSurface,
            modifier = Modifier.height(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(stringResource(Res.string.this_week), style = MaterialTheme.typography.labelLarge)
            }
        }
        IconButton(onClick = onNext, colors = headerButtonColors()) {
            Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(Res.string.next_week))
        }
    }
}

/** The seven days of the week; each shows a dot per recipe (up to three) and the selected one is filled. */
@Composable
private fun DayStrip(days: List<DaySummary>, selectedDate: LocalDate, onSelect: (LocalDate) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        days.forEach { day ->
            val selected = day.date == selectedDate
            val description = stringResource(
                Res.string.day_description,
                dayLongName(day.date),
                day.date.day,
                pluralStringResource(Res.plurals.recipe_count, day.recipeCount, day.recipeCount)
            )
            Surface(
                onClick = { onSelect(day.date) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) colors.primary else colors.surfaceContainerLowest,
                contentColor = if (selected) colors.onPrimary else colors.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .height(68.dp)
                    .semantics {
                        contentDescription = description
                        this.selected = selected
                    }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = dayShortName(day.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            selected -> colors.primaryContainer
                            day.isToday -> colors.primary
                            else -> colors.onSurfaceVariant
                        }
                    )
                    Text(
                        text = day.date.day.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!selected && day.isToday) colors.primary else Color.Unspecified
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(5.dp)) {
                        repeat(minOf(day.recipeCount, 3)) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.primaryContainer else colors.primary)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** What the week's recipes need that isn't in the reference list; opens the full breakdown. */
@Composable
private fun MissingCard(missingCount: Int, listName: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = colors.surface, contentColor = colors.tertiary, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        if (missingCount > 0) Icons.Outlined.ShoppingBasket else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (missingCount > 0) {
                        pluralStringResource(Res.plurals.missing_items_title, missingCount, missingCount)
                    } else {
                        stringResource(Res.string.nothing_missing_title)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(stringResource(Res.string.missing_items_subtitle, listName), style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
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
