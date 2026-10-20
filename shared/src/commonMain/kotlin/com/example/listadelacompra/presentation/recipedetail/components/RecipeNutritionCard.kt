package com.example.listadelacompra.presentation.recipedetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.recipe.RecipeNutrition
import com.example.listadelacompra.presentation.common.BarChart
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.ChartEntry
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.PieChart
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.SegmentedTabs
import com.example.listadelacompra.presentation.itemdetail.formatNutrient
import com.example.listadelacompra.presentation.recipedetail.BreakdownSlice
import com.example.listadelacompra.presentation.recipedetail.Nutrient
import com.example.listadelacompra.presentation.recipedetail.nutrientBars
import com.example.listadelacompra.presentation.recipedetail.nutrientSlices
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The nutrition values of the whole recipe: its energy and the rest as bars or as a pie, which the
 * user switches between. The pie only splits fat, carbohydrate, protein and fibre, since energy
 * isn't in grams and saturates and sugars are already inside fat and carbohydrate. A button breaks
 * one value at a time down by ingredient instead. Says how many ingredients were estimated or add
 * nothing, as the figures depend on it.
 */
@Composable
fun RecipeNutritionCard(nutrition: RecipeNutrition) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(Res.string.recipe_nutrition_title))
        if (nutrition.withValues == 0) {
            Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.recipe_nutrition_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return@Column
        }
        var chart by rememberSaveable { mutableIntStateOf(0) }
        var byIngredient by rememberSaveable { mutableStateOf(false) }
        // By ordinal, so it is saved the same way on every platform.
        var nutrientIndex by rememberSaveable { mutableIntStateOf(Nutrient.ENERGY.ordinal) }
        val facts = nutrition.total
        val palette = nutrientPalette(isDark = colors.background.luminance() < 0.5f)
        val separator = stringResource(Res.string.decimal_separator).first()
        val energy = facts.energyKcal?.let { stringResource(Res.string.nutrition_kcal, formatNutrient(it, separator, wholeNumber = true)) }

        Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SegmentedTabs(
                    labels = listOf(stringResource(Res.string.chart_bars), stringResource(Res.string.chart_pie)),
                    selectedIndex = chart,
                    onSelect = { chart = it }
                )
                FilterOptionChip(
                    label = stringResource(Res.string.nutrition_by_ingredient),
                    selected = byIngredient,
                    showCheck = true,
                    onClick = { byIngredient = !byIngredient }
                )
                if (byIngredient) {
                    NutrientBreakdown(
                        nutrition = nutrition,
                        nutrient = Nutrient.entries[nutrientIndex],
                        asBars = chart == 0,
                        palette = palette,
                        separator = separator,
                        onNutrientSelect = { nutrientIndex = it.ordinal }
                    )
                } else if (chart == 0) {
                    if (energy != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(Res.string.nutrition_energy), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            Text(energy, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    BarChart(barEntries(facts, palette, separator))
                } else {
                    val entries = pieEntries(facts, palette, separator)
                    if (entries.all { (it.value ?: 0.0) <= 0.0 }) {
                        Text(
                            stringResource(Res.string.chart_pie_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        PieChart(entries) {
                            if (energy != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(energy, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        val notes = buildList {
            if (byIngredient && nutrition.estimated > 0) add(stringResource(Res.string.nutrition_estimated_note))
            if (nutrition.estimated > 0) add(pluralStringResource(Res.plurals.recipe_nutrition_estimated, nutrition.estimated, nutrition.estimated))
            if (nutrition.withoutValues > 0) add(pluralStringResource(Res.plurals.recipe_nutrition_missing, nutrition.withoutValues, nutrition.withoutValues))
            add(stringResource(Res.string.nutrition_attribution))
        }
        notes.forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

/**
 * [nutrient] of the recipe split among its ingredients, with a chip per nutrient to pick another:
 * a bar per ingredient, biggest first, in the nutrient's color, or a pie with a color per
 * ingredient. Values of ingredients in units or packs are marked as estimated.
 */
@Composable
private fun NutrientBreakdown(
    nutrition: RecipeNutrition,
    nutrient: Nutrient,
    asBars: Boolean,
    palette: NutrientPalette,
    separator: Char,
    onNutrientSelect: (Nutrient) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    FilterChipRow(horizontalPadding = 0.dp) {
        Nutrient.entries.forEach {
            FilterOptionChip(label = stringResource(it.shortLabel()), selected = it == nutrient, onClick = { onNutrientSelect(it) })
        }
    }
    val total = nutrient.of(nutrition.total)?.takeIf { it > 0 }
    if (total == null) {
        Text(stringResource(Res.string.nutrition_breakdown_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        return
    }
    val totalText = amount(nutrient, total, separator)
    if (asBars) {
        Text(
            stringResource(Res.string.nutrition_breakdown_total, totalText),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        val color = palette.of(nutrient)
        BarChart(nutrientBars(nutrition.byIngredient, nutrient).map { slice -> slice.entry(nutrient, color, separator) })
    } else {
        val entries = nutrientSlices(nutrition.byIngredient, nutrient, maxSlices = palette.categorical.size).map { slice ->
            val slot = slice.colorSlot
            if (slot == null) {
                ChartEntry(
                    label = pluralStringResource(Res.plurals.nutrition_others, slice.ingredients.size, slice.ingredients.size),
                    value = slice.value,
                    valueText = amount(nutrient, slice.value, separator),
                    color = colors.outline
                )
            } else {
                slice.entry(nutrient, palette.categorical[slot], separator)
            }
        }
        PieChart(entries) {
            Text(totalText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** The entry of a one-ingredient slice: its name and value, marked when estimated. */
@Composable
private fun BreakdownSlice.entry(nutrient: Nutrient, color: Color, separator: Char): ChartEntry {
    val part = ingredients.first()
    val text = amount(nutrient, value, separator)
    return ChartEntry(
        label = part.ingredient.name,
        value = value,
        valueText = if (part.isEstimated) stringResource(Res.string.nutrition_estimated_mark, text) else text,
        color = color
    )
}

/** [value] of [nutrient] as shown: kcal for energy, grams for the rest. */
@Composable
private fun amount(nutrient: Nutrient, value: Double, separator: Char): String =
    if (nutrient == Nutrient.ENERGY) {
        stringResource(Res.string.nutrition_kcal, formatNutrient(value, separator, wholeNumber = true))
    } else {
        stringResource(Res.string.nutrition_grams, formatNutrient(value, separator))
    }

private fun Nutrient.shortLabel(): StringResource = when (this) {
    Nutrient.ENERGY -> Res.string.nutrition_energy
    Nutrient.FAT -> Res.string.nutrition_fat
    Nutrient.SATURATED_FAT -> Res.string.nutrition_saturated_short
    Nutrient.CARBOHYDRATES -> Res.string.nutrition_carbohydrates
    Nutrient.SUGARS -> Res.string.nutrition_sugars_short
    Nutrient.PROTEINS -> Res.string.nutrition_proteins
    Nutrient.FIBER -> Res.string.nutrition_fiber
    Nutrient.SALT -> Res.string.nutrition_salt
}

/**
 * The eight hues of a colorblind-checked categorical order, stepped for light or dark: one per
 * ingredient when breaking down by ingredient. Each nutrient group takes one of them (fat the
 * first, carbohydrate the second… energy the seventh); the "of which" values take their group's.
 */
private class NutrientPalette(val categorical: List<Color>) {
    val fat get() = categorical[0]
    val carbohydrates get() = categorical[1]
    val proteins get() = categorical[2]
    val fiber get() = categorical[3]
    val salt get() = categorical[4]
    val energy get() = categorical[6]

    fun of(nutrient: Nutrient): Color = when (nutrient) {
        Nutrient.ENERGY -> energy
        Nutrient.FAT, Nutrient.SATURATED_FAT -> fat
        Nutrient.CARBOHYDRATES, Nutrient.SUGARS -> carbohydrates
        Nutrient.PROTEINS -> proteins
        Nutrient.FIBER -> fiber
        Nutrient.SALT -> salt
    }
}

private fun nutrientPalette(isDark: Boolean) = NutrientPalette(
    if (isDark) {
        listOf(0xFF3987E5, 0xFFD95926, 0xFF199E70, 0xFFC98500, 0xFFD55181, 0xFF008300, 0xFF9085E9, 0xFFE66767)
    } else {
        listOf(0xFF2A78D6, 0xFFEB6834, 0xFF1BAF7A, 0xFFEDA100, 0xFFE87BA4, 0xFF008300, 0xFF6250D6, 0xFFE34948)
    }.map { Color(it) }
)

@Composable
private fun grams(value: Double?, separator: Char): String =
    value?.let { stringResource(Res.string.nutrition_grams, formatNutrient(it, separator)) } ?: "–"

@Composable
private fun barEntries(facts: NutritionFacts, palette: NutrientPalette, separator: Char) = listOf(
    ChartEntry(stringResource(Res.string.nutrition_fat), facts.fat, grams(facts.fat, separator), palette.fat),
    ChartEntry(stringResource(Res.string.nutrition_saturated_fat), facts.saturatedFat, grams(facts.saturatedFat, separator), palette.fat, isPart = true),
    ChartEntry(stringResource(Res.string.nutrition_carbohydrates), facts.carbohydrates, grams(facts.carbohydrates, separator), palette.carbohydrates),
    ChartEntry(stringResource(Res.string.nutrition_sugars), facts.sugars, grams(facts.sugars, separator), palette.carbohydrates, isPart = true),
    ChartEntry(stringResource(Res.string.nutrition_proteins), facts.proteins, grams(facts.proteins, separator), palette.proteins),
    ChartEntry(stringResource(Res.string.nutrition_fiber), facts.fiber, grams(facts.fiber, separator), palette.fiber),
    ChartEntry(stringResource(Res.string.nutrition_salt), facts.salt, grams(facts.salt, separator), palette.salt)
)

@Composable
private fun pieEntries(facts: NutritionFacts, palette: NutrientPalette, separator: Char) = listOf(
    ChartEntry(stringResource(Res.string.nutrition_fat), facts.fat, grams(facts.fat, separator), palette.fat),
    ChartEntry(stringResource(Res.string.nutrition_carbohydrates), facts.carbohydrates, grams(facts.carbohydrates, separator), palette.carbohydrates),
    ChartEntry(stringResource(Res.string.nutrition_proteins), facts.proteins, grams(facts.proteins, separator), palette.proteins),
    ChartEntry(stringResource(Res.string.nutrition_fiber), facts.fiber, grams(facts.fiber, separator), palette.fiber)
)
