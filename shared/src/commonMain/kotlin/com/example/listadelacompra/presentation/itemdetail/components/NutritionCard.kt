package com.example.listadelacompra.presentation.itemdetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.itemdetail.NutritionSource
import com.example.listadelacompra.presentation.itemdetail.formatNutrient
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The item's nutrition values per 100 g in each of [sources] (in general and in each supermarket
 * where it is sold), one at a time: a chip per source picks the [selected] one. Shows the Open Food
 * Facts product they come from and the buttons to change or remove it; with no product linked
 * there, the button to search for one instead.
 */
@Composable
fun NutritionCard(
    sources: List<NutritionSource>,
    selected: NutritionSource,
    isLinking: Boolean,
    onSelect: (NutritionSource) -> Unit,
    onSearchClick: () -> Unit,
    onUnlinkClick: () -> Unit
) {
    // With no supermarkets there is only the general source, and nothing to choose.
    if (sources.size > 1) {
        FilterChipRow(horizontalPadding = 0.dp) {
            sources.forEach { source ->
                FilterOptionChip(
                    label = sourceName(source),
                    selected = source.supermarketId == selected.supermarketId,
                    onClick = { onSelect(source) }
                )
            }
        }
    }
    val product = selected.product
    val colors = MaterialTheme.colorScheme
    when {
        isLinking -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(stringResource(Res.string.nutrition_linking), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }

        product == null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(Res.string.nutrition_none),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            OutlinedButton(onClick = onSearchClick) { Text(stringResource(Res.string.nutrition_search_button)) }
        }

        else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = productTitle(product),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    NutritionRows(product.nutrition)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.nutrition_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                TextButton(onClick = onUnlinkClick) { Text(stringResource(Res.string.nutrition_unlink)) }
                TextButton(onClick = onSearchClick) { Text(stringResource(Res.string.nutrition_change), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** "General" or the supermarket's name. */
@Composable
fun sourceName(source: NutritionSource): String =
    source.supermarketName ?: stringResource(Res.string.nutrition_general)

/** The product's name followed by its brand, when known. */
fun productTitle(product: NutritionProduct): String =
    product.brand?.let { "${product.name} · $it" } ?: product.name

/** One row per value, as on food labels: the "of which" ones indented under their group. */
@Composable
private fun NutritionRows(facts: NutritionFacts) {
    val rows = listOf(
        NutrientRow(Res.string.nutrition_energy, facts.energyKcal, isEnergy = true),
        NutrientRow(Res.string.nutrition_fat, facts.fat),
        NutrientRow(Res.string.nutrition_saturated_fat, facts.saturatedFat, isPart = true),
        NutrientRow(Res.string.nutrition_carbohydrates, facts.carbohydrates),
        NutrientRow(Res.string.nutrition_sugars, facts.sugars, isPart = true),
        NutrientRow(Res.string.nutrition_fiber, facts.fiber),
        NutrientRow(Res.string.nutrition_proteins, facts.proteins),
        NutrientRow(Res.string.nutrition_salt, facts.salt)
    )
    val colors = MaterialTheme.colorScheme
    val separator = stringResource(Res.string.decimal_separator).first()
    rows.forEach { row ->
        HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
        Row(modifier = Modifier.padding(start = if (row.isPart) 32.dp else 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)) {
            Text(
                stringResource(row.label),
                style = MaterialTheme.typography.bodyMedium,
                color = if (row.isPart) colors.onSurfaceVariant else colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = row.value?.let {
                    val number = formatNutrient(it, separator, wholeNumber = row.isEnergy)
                    stringResource(if (row.isEnergy) Res.string.nutrition_kcal else Res.string.nutrition_grams, number)
                } ?: "–",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (row.isPart) FontWeight.Normal else FontWeight.SemiBold
            )
        }
    }
}

private data class NutrientRow(
    val label: StringResource,
    val value: Double?,
    val isEnergy: Boolean = false,
    val isPart: Boolean = false
)
