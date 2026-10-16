package com.example.listadelacompra.presentation.recipedetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.recipe.startOfWeek
import com.example.listadelacompra.domain.recipe.weekDays
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.RepeatWeeklySwitch
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.dayShortName
import com.example.listadelacompra.presentation.common.everyDayName
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.weekRangeText
import com.example.listadelacompra.presentation.recipedetail.PlanRemoval
import com.example.listadelacompra.presentation.recipedetail.PlanSlot
import com.example.listadelacompra.presentation.recipedetail.PlanWeek
import com.example.listadelacompra.resources.*
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/**
 * Plans a recipe for one or more days (of this week or another) at a meal, those days only or
 * every week. The days it is already planned for that meal come marked, with a repeat icon when
 * they repeat every week, and unmarking one takes it out; a day that repeats asks first whether
 * to take out only that day or stop repeating it. Nothing changes until confirmed.
 *
 * [planWeek] is when the recipe is planned in the week asked for with [onWeekChange], starting
 * with [initialWeekStart].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanRecipeSheet(
    planWeek: PlanWeek?,
    initialWeekStart: LocalDate,
    initialMeal: MealType,
    onWeekChange: (LocalDate) -> Unit,
    onConfirm: (added: Set<PlanSlot>, repeatWeekly: Boolean, removed: Collection<PlanRemoval>) -> Unit,
    onDismiss: () -> Unit
) {
    var weekStart by remember { mutableStateOf(initialWeekStart) }
    var meal by remember { mutableStateOf(initialMeal) }
    var repeatWeekly by remember { mutableStateOf(false) }
    var added by remember { mutableStateOf(emptySet<PlanSlot>()) }
    var removed by remember { mutableStateOf(emptyMap<PlanSlot, PlanRemoval>()) }
    var recurringToRemove by remember { mutableStateOf<MealPlanEntry?>(null) }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(weekStart) { onWeekChange(weekStart) }
    // Until the week shown has loaded its days can't be told apart, so they don't respond.
    val isLoaded = planWeek?.weekStart == weekStart
    val existing = if (isLoaded) planWeek.entries.associateBy { PlanSlot(it.date, it.meal) } else emptyMap()

    fun isPlanned(slot: PlanSlot) = slot in added || (slot in existing && slot !in removed)

    fun repeats(slot: PlanSlot) =
        (existing[slot]?.isRecurring == true && slot !in removed) || (slot in added && repeatWeekly)

    fun toggle(slot: PlanSlot) {
        val entry = existing[slot]
        when {
            slot in added -> added = added - slot
            slot in removed -> removed = removed - slot
            entry == null -> added = added + slot
            entry.isRecurring -> recurringToRemove = entry
            else -> removed = removed + (slot to PlanRemoval(entry))
        }
    }

    AppSheet(
        title = stringResource(Res.string.plan_recipe_title),
        onDismiss = onDismiss,
        buttons = {
            SheetButtons(
                confirmLabel = stringResource(if (removed.isEmpty()) Res.string.plan_recipe_action else Res.string.save_plan),
                onConfirm = { onConfirm(added, repeatWeekly, removed.values) },
                onDismiss = onDismiss,
                confirmEnabled = added.isNotEmpty() || removed.isNotEmpty()
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.meal_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MealType.entries.forEach { option ->
                    val plannedDays = weekStart.weekDays().count { isPlanned(PlanSlot(it, option)) }
                    FilterOptionChip(
                        label = stringResource(option.labelRes()),
                        selected = meal == option,
                        count = plannedDays.takeIf { it > 0 },
                        showCheck = true
                    ) { meal = option }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.days_label), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { weekStart = weekStart.minus(DatePeriod(days = 7)) },
                    colors = headerButtonColors(),
                    shape = HeaderButtonShape
                ) { Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(Res.string.previous_week)) }
                Text(
                    text = weekRangeText(weekStart),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { weekStart = weekStart.plus(DatePeriod(days = 7)) },
                    colors = headerButtonColors(),
                    shape = HeaderButtonShape
                ) { Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(Res.string.next_week)) }
            }
            val slots = weekStart.weekDays().map { PlanSlot(it, meal) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                slots.forEach { slot ->
                    FilterOptionChip(
                        label = "${dayShortName(slot.date)} ${slot.date.day}",
                        selected = isPlanned(slot),
                        showCheck = true,
                        selectedIcon = if (repeats(slot)) Icons.Filled.Repeat else Icons.Filled.Check
                    ) { if (isLoaded) toggle(slot) }
                }
            }
            if (slots.any { isPlanned(it) && repeats(it) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Repeat, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(stringResource(Res.string.recurring_day_title), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }
        val addedDays = added.map { it.date.dayOfWeek }.distinct()
        RepeatWeeklySwitch(
            subtitle = if (addedDays.size == 1) everyDayName(added.first().date) else stringResource(Res.string.repeat_new_days),
            checked = repeatWeekly
        ) { repeatWeekly = it }
    }

    recurringToRemove?.let { entry ->
        val slot = PlanSlot(entry.date, entry.meal)
        fun remove(stopRepeating: Boolean) {
            removed = removed + (slot to PlanRemoval(entry, stopRepeating))
            recurringToRemove = null
        }
        AlertDialog(
            onDismissRequest = { recurringToRemove = null },
            icon = { Icon(Icons.Filled.Repeat, contentDescription = null) },
            title = { Text(stringResource(Res.string.recurring_day_title)) },
            text = { Text(stringResource(Res.string.recurring_day_message, everyDayName(entry.date), stringResource(entry.meal.labelRes()))) },
            confirmButton = {
                TextButton(onClick = { remove(stopRepeating = true) }) { Text(stringResource(Res.string.stop_repeating)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { recurringToRemove = null }) { Text(stringResource(Res.string.cancel)) }
                    TextButton(onClick = { remove(stopRepeating = false) }) { Text(stringResource(Res.string.remove_only_this_day)) }
                }
            }
        )
    }
}
