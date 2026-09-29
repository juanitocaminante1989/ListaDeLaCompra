package com.example.listadelacompra.presentation.supermarkets.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.detail.components.labelRes

/**
 * Bottom sheet to create or edit a supermarket: its name and its items. The chosen items show as
 * chips that remove them; below, a search over [items] adds the ones not chosen yet. A button
 * next to the header adds every item at once, or removes them all when all were chosen.
 * The sheet is full height with pinned buttons because it grows while items are added.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupermarketSheet(
    title: String,
    confirmLabel: String,
    items: List<Item>,
    initialName: String = "",
    initialItemIds: Set<Long> = emptySet(),
    onConfirm: (name: String, itemIds: Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var itemIds by remember { mutableStateOf(initialItemIds) }
    var query by remember { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme

    // Items come sorted by name, so both the chips and the results keep that order.
    val selected = items.filter { it.id in itemIds }
    // Every item not added yet, so the whole catalogue can be scrolled through; the search narrows
    // it down, with names starting with the text first.
    val results = remember(query, items, itemIds) {
        val q = query.trim()
        items
            .filter { it.id !in itemIds && it.name.contains(q, ignoreCase = true) }
            .sortedBy { !it.name.startsWith(q, ignoreCase = true) }
    }

    val allSelected = items.isNotEmpty() && items.all { it.id in itemIds }

    AppSheet(
        title = title,
        onDismiss = onDismiss,
        fullHeight = true,
        buttons = {
            SheetButtons(
                confirmLabel = confirmLabel,
                onConfirm = { onConfirm(name.trim(), itemIds) },
                onDismiss = onDismiss,
                confirmEnabled = name.isNotBlank()
            )
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(Res.string.supermarket_name_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.supermarket_items_hint),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (items.isNotEmpty()) {
                    TextButton(onClick = { itemIds = if (allSelected) emptySet() else items.mapTo(HashSet()) { it.id } }) {
                        Text(stringResource(if (allSelected) Res.string.remove_all_items else Res.string.add_all_items))
                    }
                }
            }
            if (selected.isEmpty()) {
                Text(
                    text = stringResource(
                        if (items.isEmpty()) Res.string.supermarket_no_items_created else Res.string.supermarket_no_items_selected
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    selected.forEach { item ->
                        SelectedItemChip(item) { itemIds = itemIds - item.id }
                    }
                }
            }
        }

        // Nothing left to search once every item was added.
        if (items.isNotEmpty() && !allSelected) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(query, { query = it }, placeholder = stringResource(Res.string.search_items_to_add_hint))
                when {
                    results.isNotEmpty() -> SearchResults(results) { item -> itemIds = itemIds + item.id }
                    query.isNotBlank() -> Text(
                        text = stringResource(Res.string.no_search_results, query.trim()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedItemChip(item: Item, onRemove: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val removeLabel = stringResource(Res.string.remove_item_from_supermarket, item.name)
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = {
            Icon(Icons.Filled.Close, contentDescription = removeLabel, modifier = Modifier.size(InputChipDefaults.IconSize))
        },
        shape = RoundedCornerShape(20.dp),
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = colors.tertiaryContainer,
            selectedLabelColor = colors.onTertiaryContainer,
            selectedTrailingIconColor = colors.onTertiaryContainer
        )
    )
}

/** Items the supermarket doesn't have yet that match the search (all of them if empty); tapping one adds it. */
@Composable
private fun SearchResults(items: List<Item>, onAdd: (Item) -> Unit) {
    val colors = MaterialTheme.colorScheme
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
                val addLabel = stringResource(Res.string.add_item_to_supermarket, item.name)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(onClickLabel = addLabel) { onAdd(item) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(item.unit.labelRes()),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Icon(Icons.Filled.Add, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
