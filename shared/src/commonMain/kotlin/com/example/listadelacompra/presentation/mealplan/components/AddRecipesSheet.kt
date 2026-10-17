package com.example.listadelacompra.presentation.mealplan.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.RepeatWeeklySwitch
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.dayLongName
import com.example.listadelacompra.presentation.common.everyDayName
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.plannedDaysText
import com.example.listadelacompra.presentation.common.recipeMeta
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Picks one or several [recipes] to plan for a meal of [date], that day only or the same day of
 * every week. Each recipe shows the days of the week it is already planned for ([plannedDates]).
 * Without recipes it offers to create one. No meal is chosen at first: adding needs one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddRecipesSheet(
    date: LocalDate,
    recipes: List<Recipe>,
    plannedDates: Map<Long, List<LocalDate>>,
    onConfirm: (meal: MealType, recipeIds: Set<Long>, repeatWeekly: Boolean) -> Unit,
    onCreateRecipe: () -> Unit,
    onDismiss: () -> Unit
) {
    var meal by remember { mutableStateOf<MealType?>(null) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var repeatWeekly by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val matches = recipes.filter { it.name.contains(query.trim(), ignoreCase = true) }

    AppSheet(
        title = stringResource(Res.string.add_recipes_title),
        onDismiss = onDismiss,
        fullHeight = recipes.size > 4,
        buttons = {
            SheetButtons(
                confirmLabel = if (selected.isEmpty()) {
                    stringResource(Res.string.add_recipes_none_selected)
                } else {
                    pluralStringResource(Res.plurals.add_recipes_action, selected.size, selected.size)
                },
                onConfirm = { meal?.let { onConfirm(it, selected, repeatWeekly) } },
                onDismiss = onDismiss,
                confirmEnabled = selected.isNotEmpty() && meal != null
            )
        }
    ) {
        Text(
            text = stringResource(Res.string.add_recipes_subtitle, dayLongName(date), date.day),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.meal_label),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MealType.entries.forEach { option ->
                    FilterOptionChip(stringResource(option.labelRes()), meal == option, showCheck = true) { meal = option }
                }
            }
        }

        RepeatWeeklySwitch(everyDayName(date), repeatWeekly) { repeatWeekly = it }

        if (recipes.isEmpty()) {
            Text(
                text = stringResource(Res.string.no_recipes_yet),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant
            )
            FilledTonalButton(onClick = onCreateRecipe) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.create_recipe_action), modifier = Modifier.padding(start = 8.dp))
            }
            return@AppSheet
        }

        SearchField(query, { query = it }, placeholder = stringResource(Res.string.search_recipes_hint))

        if (matches.isEmpty()) {
            NoSearchResults(query)
        } else {
            Column {
                matches.forEachIndexed { index, recipe ->
                    val checked = recipe.id in selected
                    val planned = plannedDates[recipe.id].orEmpty()
                    ListRow(
                        title = recipe.name,
                        shape = cardShape(index, matches.size),
                        showDivider = index > 0,
                        onClick = { selected = if (checked) selected - recipe.id else selected + recipe.id },
                        onClickRole = Role.Checkbox,
                        meta = recipeMeta(recipe),
                        leading = { RoundCheck(checked = checked, onCheckedChange = null) },
                        tags = if (planned.isNotEmpty()) {
                            {
                                Tag(
                                    stringResource(Res.string.recipe_planned_days, plannedDaysText(planned)),
                                    Icons.Outlined.CalendarMonth,
                                    colors.primaryContainer,
                                    colors.onPrimaryContainer
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        TextButton(onClick = onCreateRecipe) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(Res.string.create_recipe_action), modifier = Modifier.padding(start = 8.dp))
        }
    }
}
