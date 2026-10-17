package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Switch
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.domain.recipe.endOfWeek
import com.example.listadelacompra.resources.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.background
import androidx.compose.ui.unit.Dp

/** The string resource with the name of the meal. */
fun MealType.labelRes(): StringResource = when (this) {
    MealType.BREAKFAST -> Res.string.meal_breakfast
    MealType.LUNCH -> Res.string.meal_lunch
    MealType.SNACK -> Res.string.meal_snack
    MealType.DINNER -> Res.string.meal_dinner
}

/** One-letter name of the day of the week ("L", "M", "X"…). */
@Composable
fun dayShortName(date: LocalDate): String = stringArrayResource(Res.array.days_short)[date.dayOfWeek.isoDayNumber - 1]

/** Full name of the day of the week ("Lunes"…). */
@Composable
fun dayLongName(date: LocalDate): String = stringArrayResource(Res.array.days_long)[date.dayOfWeek.isoDayNumber - 1]

/** "Todos los domingos": the day of the week of [date], repeated every week. */
@Composable
fun everyDayName(date: LocalDate): String = stringArrayResource(Res.array.days_every)[date.dayOfWeek.isoDayNumber - 1]

/** "5 – 11 oct", or "28 sep – 4 oct" when the week spans two months. */
@Composable
fun weekRangeText(weekStart: LocalDate): String {
    val months = stringArrayResource(Res.array.months_short)
    val end = weekStart.endOfWeek()
    return if (weekStart.month == end.month) {
        stringResource(Res.string.week_range_same_month, weekStart.day, end.day, months[end.month.number - 1])
    } else {
        stringResource(Res.string.week_range, weekStart.day, months[weekStart.month.number - 1], end.day, months[end.month.number - 1])
    }
}

/** The days a recipe is planned for, by their one-letter names: "L, D". */
@Composable
fun plannedDaysText(dates: List<LocalDate>): String =
    dates.distinct().sorted().map { dayShortName(it) }.joinToString(", ")

/** "6 ingredientes · 45 min", leaving out the time when the recipe has none. */
@Composable
fun recipeMeta(recipe: Recipe): String {
    val ingredients = pluralStringResource(Res.plurals.ingredient_count, recipe.ingredients.size, recipe.ingredients.size)
    val minutes = recipe.prepMinutes ?: return ingredients
    return stringResource(Res.string.recipe_meta, ingredients, pluralStringResource(Res.plurals.minutes_short, minutes, minutes))
}

/** Leading tile of the rows that stand for a recipe. */
@Composable
fun RecipeIcon() {
    val colors = MaterialTheme.colorScheme
    RowIcon(Icons.Outlined.Restaurant, colors.primaryContainer, colors.onPrimaryContainer)
}

/**
 * Tag saying how many ingredients of a recipe are still missing ([missingCount], counted as each
 * screen needs), or that the user has them all. Nothing when there is no list to compare with
 * ([missingCount] null) or no ingredients.
 */
@Composable
fun MissingTag(missingCount: Int?, ingredientCount: Int) {
    if (missingCount == null || ingredientCount == 0) return
    val colors = MaterialTheme.colorScheme
    if (missingCount > 0) {
        Tag(
            pluralStringResource(Res.plurals.missing_count_short, missingCount, missingCount),
            Icons.Outlined.Restaurant,
            colors.secondaryContainer,
            colors.onSecondaryContainer
        )
    } else {
        Tag(stringResource(Res.string.have_everything_short), Icons.Filled.Check, colors.tertiaryContainer, colors.onTertiaryContainer)
    }
}

/** Small label with the status of an ingredient in the reference list. */
@Composable
fun StatusChip(status: IngredientStatus) {
    val colors = MaterialTheme.colorScheme
    val (label, container, content) = when (status) {
        IngredientStatus.MISSING -> Triple(Res.string.status_missing, colors.secondaryContainer, colors.onSecondaryContainer)
        IngredientStatus.IN_LIST -> Triple(Res.string.status_in_list, colors.primaryContainer, colors.onPrimaryContainer)
        IngredientStatus.BOUGHT -> Triple(Res.string.status_bought, colors.surfaceContainer, colors.onSurfaceVariant)
    }
    Surface(shape = RoundedCornerShape(8.dp), color = container, contentColor = content) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .widthIn(min = 72.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Pill showing the list ingredients are compared with; tapping it opens the menu to pick another.
 * [label] is what the pill reads, the list name by default.
 */
@Composable
fun ListSelector(
    lists: List<ShoppingList>,
    selected: ShoppingList,
    onSelect: (Long) -> Unit,
    label: String = selected.name,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainerLowest,
            contentColor = colors.onSurface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.heightIn(min = 40.dp)
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp).height(40.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            lists.forEach { list ->
                DropdownMenuItem(
                    text = { Text(list.name) },
                    onClick = {
                        onSelect(list.id)
                        expanded = false
                    },
                    trailingIcon = if (list.id == selected.id) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

/** Header of a group of rows that doesn't fold: serif [title] and a muted [trailing] text. */
@Composable
fun SectionHeader(title: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Switch to repeat what is being planned every week; [subtitle] says on which days ("Todos los
 * domingos").
 */
@Composable
fun RepeatWeeklySwitch(subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Filled.Repeat, contentDescription = null, tint = colors.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.repeat_weekly), style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            // The whole row toggles, so the switch only shows the state.
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

/**
 * The picture spot of a recipe until recipes have photos: a block in one of the palette's soft
 * colors, picked by [recipeId] so each recipe keeps its own, with the recipe icon in the middle.
 */
@Composable
fun RecipeArt(recipeId: Long, modifier: Modifier = Modifier, iconSize: Dp = 28.dp) {
    val colors = MaterialTheme.colorScheme
    val tones = listOf(
        colors.secondaryContainer to colors.onSecondaryContainer,
        colors.tertiaryContainer to colors.onTertiaryContainer,
        colors.primaryContainer to colors.onPrimaryContainer,
        colors.surfaceContainerHighest to colors.onSurfaceVariant
    )
    val (container, content) = tones[(recipeId % tones.size).toInt()]
    Box(contentAlignment = Alignment.Center, modifier = modifier.background(container)) {
        Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}
