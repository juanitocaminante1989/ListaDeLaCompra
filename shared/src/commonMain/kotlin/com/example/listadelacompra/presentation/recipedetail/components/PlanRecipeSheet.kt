package com.example.listadelacompra.presentation.recipedetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.today
import com.example.listadelacompra.domain.recipe.weekDays
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.RepeatWeeklySwitch
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.dayShortName
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.weekRangeText
import com.example.listadelacompra.resources.*
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/** Picks a day (of this week or another) and a meal to plan a recipe for, that day only or every week. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanRecipeSheet(onConfirm: (date: LocalDate, meal: MealType, repeatWeekly: Boolean) -> Unit, onDismiss: () -> Unit) {
    val today = remember { today() }
    var weekStart by remember { mutableStateOf(today.startOfWeek()) }
    var date by remember { mutableStateOf(today) }
    var meal by remember { mutableStateOf(MealType.LUNCH) }
    var repeatWeekly by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    AppSheet(
        title = stringResource(Res.string.plan_recipe_title),
        onDismiss = onDismiss,
        buttons = {
            SheetButtons(
                confirmLabel = stringResource(Res.string.plan_recipe_action),
                onConfirm = { onConfirm(date, meal, repeatWeekly) },
                onDismiss = onDismiss
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.day_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        weekStart = weekStart.minus(DatePeriod(days = 7))
                        date = weekStart
                    },
                    colors = headerButtonColors()
                ) { Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(Res.string.previous_week)) }
                Text(
                    text = weekRangeText(weekStart),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        weekStart = weekStart.plus(DatePeriod(days = 7))
                        date = weekStart
                    },
                    colors = headerButtonColors()
                ) { Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(Res.string.next_week)) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                weekStart.weekDays().forEach { day ->
                    FilterOptionChip("${dayShortName(day)} ${day.day}", day == date) { date = day }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.meal_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MealType.entries.forEach { option ->
                    FilterOptionChip(stringResource(option.labelRes()), meal == option, showCheck = true) { meal = option }
                }
            }
        }
        RepeatWeeklySwitch(date, repeatWeekly) { repeatWeekly = it }
    }
}
