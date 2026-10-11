package com.example.listadelacompra.presentation.detail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.SheetButtons

/** What the user entered in an [ItemSheet]. */
data class ItemInput(
    val name: String,
    val quantity: Int,
    val unit: ItemUnit,
    val categoryId: Long?,
    val listIds: Set<Long>,
    val supermarketIds: Set<Long>,
    /** The existing item picked from the suggestions, or null to add one by name. */
    val existingItemId: Long?
)

private const val MAX_SUGGESTIONS = 5

/**
 * Bottom sheet to create or edit an item: name, quantity stepper, unit and category chips.
 * With [suggestions], typing a name offers matching existing items to pick instead.
 * [showQuantity] is false outside a list, where there is no quantity to set; [lists], when not
 * empty, adds chips to choose which lists the item is in; [supermarkets] does the same for the
 * supermarkets where it can be bought. With [keepExistingItemDetails], once the name is that of an
 * existing item (picked or typed) its category and supermarkets aren't asked again: the item keeps
 * its own.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemSheet(
    title: String,
    initialName: String = "",
    initialQuantity: String = "1",
    initialUnit: ItemUnit = ItemUnit.UNITS,
    categories: List<Category> = emptyList(),
    initialCategoryId: Long? = null,
    showQuantity: Boolean = true,
    lists: List<ShoppingList> = emptyList(),
    initialListIds: Set<Long> = emptySet(),
    supermarkets: List<Supermarket> = emptyList(),
    initialSupermarketIds: Set<Long> = emptySet(),
    suggestions: List<Item> = emptyList(),
    keepExistingItemDetails: Boolean = false,
    onConfirm: (ItemInput) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var quantityText by remember { mutableStateOf(initialQuantity) }
    var unit by remember { mutableStateOf(initialUnit) }
    var categoryId by remember { mutableStateOf(initialCategoryId) }
    var listIds by remember { mutableStateOf(initialListIds) }
    var supermarketIds by remember { mutableStateOf(initialSupermarketIds) }
    var pickedItemId by remember { mutableStateOf<Long?>(null) }

    // The existing item the name stands for, when its details are kept.
    val existingItem = if (keepExistingItemDetails) {
        suggestions.firstOrNull { it.id == pickedItemId }
            ?: suggestions.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
    } else {
        null
    }
    // A name typed in full instead of picked takes the unit of its item too; reopening the sheet
    // with its initial name keeps the unit it was given.
    LaunchedEffect(existingItem?.id) {
        if (existingItem != null && pickedItemId == null && !name.trim().equals(initialName, ignoreCase = true)) {
            unit = existingItem.unit
        }
    }

    val quantity = if (showQuantity) quantityText.toIntOrNull() else 1
    val isValid = name.isNotBlank() && quantity != null && quantity > 0
    // Names starting with the text go first; nothing is offered once an item has been picked.
    val matches = remember(name, suggestions, pickedItemId) {
        val query = name.trim()
        if (query.isEmpty() || pickedItemId != null) {
            emptyList()
        } else {
            suggestions
                .filter { it.name.contains(query, ignoreCase = true) }
                .sortedWith(
                    compareBy<Item> { !it.name.startsWith(query, ignoreCase = true) }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                )
                .take(MAX_SUGGESTIONS)
        }
    }
    val colors = MaterialTheme.colorScheme

    AppSheet(title = title, onDismiss = onDismiss) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                pickedItemId = null
            },
            label = { Text(stringResource(Res.string.item_name_hint)) },
            supportingText = when {
                existingItem != null -> {
                    { Text(stringResource(Res.string.item_existing_keeps_details)) }
                }
                pickedItemId != null -> {
                    { Text(stringResource(Res.string.item_existing_picked)) }
                }
                else -> null
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (matches.isNotEmpty()) {
            Suggestions(matches, categories) { item ->
                name = item.name
                unit = item.unit
                categoryId = item.categoryId
                pickedItemId = item.id
            }
        }

        if (showQuantity) {
            Section(stringResource(Res.string.item_quantity_hint)) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surfaceContainerLowest,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(3.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { quantityText = ((quantity ?: 1) - 1).coerceAtLeast(1).toString() },
                            enabled = (quantity ?: 0) > 1
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = stringResource(Res.string.decrease_quantity))
                        }
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input -> if (input.all { it.isDigit() }) quantityText = input },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.surfaceContainerLowest,
                                unfocusedBorderColor = colors.surfaceContainerLowest
                            ),
                            modifier = Modifier.width(80.dp)
                        )
                        FilledIconButton(onClick = { quantityText = ((quantity ?: 0) + 1).toString() }) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.increase_quantity))
                        }
                    }
                }
            }
        }

        Section(stringResource(Res.string.item_unit_hint)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ItemUnit.entries.forEach { option ->
                    FilterChip(
                        selected = unit == option,
                        onClick = { unit = option },
                        label = { Text(stringResource(option.labelRes())) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primary,
                            selectedLabelColor = colors.onPrimary
                        ),
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
        }

        if (existingItem == null) Section(stringResource(Res.string.item_category_hint)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OptionChip(stringResource(Res.string.category_none), categoryId == null) { categoryId = null }
                categories.forEach { category ->
                    OptionChip(category.name, categoryId == category.id) { categoryId = category.id }
                }
            }
        }

        if (lists.isNotEmpty()) {
            Section(stringResource(Res.string.item_lists_hint)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    lists.forEach { list ->
                        OptionChip(list.name, list.id in listIds) {
                            listIds = if (list.id in listIds) listIds - list.id else listIds + list.id
                        }
                    }
                }
            }
        }

        if (supermarkets.isNotEmpty() && existingItem == null) {
            val allSupermarkets = supermarkets.all { it.id in supermarketIds }
            Section(
                label = stringResource(Res.string.item_supermarkets_hint),
                action = {
                    TextButton(
                        onClick = {
                            supermarketIds = if (allSupermarkets) emptySet() else supermarkets.mapTo(HashSet()) { it.id }
                        }
                    ) {
                        Text(stringResource(if (allSupermarkets) Res.string.deselect_all else Res.string.select_all))
                    }
                }
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    supermarkets.forEach { supermarket ->
                        OptionChip(supermarket.name, supermarket.id in supermarketIds) {
                            supermarketIds = if (supermarket.id in supermarketIds) {
                                supermarketIds - supermarket.id
                            } else {
                                supermarketIds + supermarket.id
                            }
                        }
                    }
                }
            }
        }

        SheetButtons(
            confirmLabel = stringResource(Res.string.accept),
            onConfirm = {
                val input = ItemInput(name.trim(), quantity ?: 0, unit, categoryId, listIds, supermarketIds, pickedItemId)
                onConfirm(
                    if (existingItem != null) {
                        input.copy(categoryId = existingItem.categoryId, supermarketIds = emptySet(), existingItemId = existingItem.id)
                    } else {
                        input
                    }
                )
            },
            onDismiss = onDismiss,
            confirmEnabled = isValid
        )
    }
}

/** Labelled block of the sheet; [action] is an optional button at the end of the label. */
@Composable
private fun Section(label: String, action: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            action?.invoke()
        }
        content()
    }
}

/** Existing items matching the typed name, with their category (or unit) to tell them apart. */
@Composable
private fun Suggestions(items: List<Item>, categories: List<Category>, onPick: (Item) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val categoryNames = categories.associate { it.id to it.name }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onPick(item) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = item.categoryId?.let(categoryNames::get) ?: stringResource(item.unit.labelRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.height(40.dp)
    )
}
