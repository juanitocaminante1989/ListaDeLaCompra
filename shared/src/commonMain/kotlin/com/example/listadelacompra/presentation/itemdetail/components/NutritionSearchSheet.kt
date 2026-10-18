package com.example.listadelacompra.presentation.itemdetail.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.itemdetail.NutritionSearchResult
import com.example.listadelacompra.presentation.itemdetail.NutritionSearchState
import com.example.listadelacompra.presentation.itemdetail.NutritionSource
import com.example.listadelacompra.presentation.itemdetail.formatNutrient
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * Searches Open Food Facts, starting with [initialQuery] (the item's name), and lists the products
 * found with their energy and shops. Once one is picked, asks where it is bought among [sources]
 * (in general or one of the item's supermarkets), starting with the supermarket Open Food Facts
 * suggests or else [initialSupermarketId], and calls [onPick] with the choice. With no
 * supermarkets, it is linked in general straight away.
 */
@Composable
fun NutritionSearchSheet(
    initialQuery: String,
    state: NutritionSearchState,
    sources: List<NutritionSource>,
    initialSupermarketId: Long?,
    onSearch: (String) -> Unit,
    onPick: (NutritionProduct, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf(initialQuery) }
    var picked by remember { mutableStateOf<NutritionSearchResult?>(null) }
    var target by remember { mutableStateOf(initialSupermarketId) }
    // Searching only when the sheet opens or the user asks keeps within the service's rate limits.
    LaunchedEffect(Unit) { if (query.isNotBlank()) onSearch(query) }

    val current = picked
    AppSheet(
        title = stringResource(if (current == null) Res.string.nutrition_search_title else Res.string.nutrition_target_title),
        onDismiss = onDismiss,
        fullHeight = current == null,
        buttons = {
            if (current == null) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) { Text(stringResource(Res.string.close)) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { picked = null },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) { Text(stringResource(Res.string.back)) }
                    Button(
                        onClick = { onPick(current.product, target) },
                        modifier = Modifier
                            .weight(2f)
                            .height(52.dp)
                    ) { Text(stringResource(Res.string.nutrition_link)) }
                }
            }
        }
    ) {
        if (current == null) {
            SearchStep(
                query = query,
                onQueryChange = { query = it },
                state = state,
                onSearch = onSearch,
                onPick = { result ->
                    if (sources.size == 1) {
                        onPick(result.product, null)
                    } else {
                        target = result.suggestedSupermarketId ?: initialSupermarketId
                        picked = result
                    }
                }
            )
        } else {
            TargetStep(current, sources, target, onTargetChange = { target = it })
        }
    }
}

@Composable
private fun SearchStep(
    query: String,
    onQueryChange: (String) -> Unit,
    state: NutritionSearchState,
    onSearch: (String) -> Unit,
    onPick: (NutritionSearchResult) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(stringResource(Res.string.nutrition_search_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearch(query) }),
        trailingIcon = {
            IconButton(onClick = { onSearch(query) }, enabled = query.isNotBlank()) {
                Icon(Icons.Outlined.Search, contentDescription = stringResource(Res.string.nutrition_search))
            }
        },
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surfaceContainerLowest,
            unfocusedContainerColor = colors.surfaceContainerLowest
        ),
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        stringResource(Res.string.nutrition_search_hint),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    val results = state.results
    when {
        state.isSearching -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.failed -> StatusText(stringResource(Res.string.nutrition_search_failed))
        results == null -> Unit
        results.isEmpty() -> StatusText(stringResource(Res.string.nutrition_search_empty))
        else -> Column {
            results.forEachIndexed { index, result ->
                ProductRow(result.product, index, results.size, onClick = { onPick(result) })
            }
        }
    }
    Text(
        stringResource(Res.string.nutrition_attribution),
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
}

/** The product picked and a chip per place to link it to; tells which one Open Food Facts suggests. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetStep(
    result: NutritionSearchResult,
    sources: List<NutritionSource>,
    target: Long?,
    onTargetChange: (Long?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Text(
            productTitle(result.product),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(16.dp)
        )
    }
    Text(stringResource(Res.string.nutrition_target_hint), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sources.forEach { source ->
            FilterOptionChip(
                label = sourceName(source),
                selected = source.supermarketId == target,
                showCheck = true,
                onClick = { onTargetChange(source.supermarketId) }
            )
        }
    }
    sources.firstOrNull { it.supermarketId != null && it.supermarketId == result.suggestedSupermarketId }?.let {
        StatusText(stringResource(Res.string.nutrition_target_suggested, sourceName(it)))
    }
    sources.firstOrNull { it.supermarketId == target }?.product
        ?.takeIf { it.code != result.product.code }
        ?.let { StatusText(stringResource(Res.string.nutrition_target_replaces, productTitle(it))) }
}

@Composable
private fun StatusText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A product found: its name and brand, the shops that sell it, and its energy per 100 g when known. */
@Composable
private fun ProductRow(product: NutritionProduct, index: Int, count: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val separator = stringResource(Res.string.decimal_separator).first()
    Surface(shape = cardShape(index, count), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.clickable(onClick = onClick)) {
            if (index > 0) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        product.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    product.brand?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (product.stores.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.nutrition_stores, product.stores.joinToString(", ")),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                product.nutrition.energyKcal?.let {
                    Text(
                        stringResource(Res.string.nutrition_kcal, formatNutrient(it, separator, wholeNumber = true)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
