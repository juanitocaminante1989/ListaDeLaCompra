package com.example.listadelacompra.presentation.supermarkets.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.presentation.detail.components.labelRes

/** Which items of the catalogue the supermarket sheet shows. */
private enum class MembershipFilter { ALL, ADDED, NOT_ADDED }

/**
 * Bottom sheet to create or edit a supermarket: its name and its items. Every item appears once,
 * with the same round check as the items of a list: checked means the supermarket has it. The
 * search and the "all / added / not added" chips narrow that single list, so the sheet scrolls
 * through one list only however many items there are; name, search and chips stay on top.
 */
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
    var filter by remember { mutableStateOf(MembershipFilter.ALL) }
    val colors = MaterialTheme.colorScheme

    // Items come sorted by name; a checked item stays where it is instead of jumping to another place.
    val visible = remember(query, filter, items, itemIds) {
        val q = query.trim()
        items.filter {
            it.name.contains(q, ignoreCase = true) && when (filter) {
                MembershipFilter.ALL -> true
                MembershipFilter.ADDED -> it.id in itemIds
                MembershipFilter.NOT_ADDED -> it.id !in itemIds
            }
        }
    }
    val addedCount = items.count { it.id in itemIds }
    val allVisibleAdded = visible.isNotEmpty() && visible.all { it.id in itemIds }

    AppSheet(
        title = title,
        onDismiss = onDismiss,
        fullHeight = true,
        scrollable = false,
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

        if (items.isEmpty()) {
            Text(
                text = stringResource(Res.string.supermarket_no_items_created),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(query, { query = it })
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    MembershipFilter.entries.forEach { option ->
                        val count = when (option) {
                            MembershipFilter.ALL -> items.size
                            MembershipFilter.ADDED -> addedCount
                            MembershipFilter.NOT_ADDED -> items.size - addedCount
                        }
                        FilterOptionChip(stringResource(option.labelRes()), filter == option, count = count) { filter = option }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Summary of the whole supermarket, plus the shortcut that acts on what is shown.
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                    Text(
                        text = stringResource(Res.string.supermarket_added_count, addedCount, items.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (visible.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val visibleIds = visible.mapTo(HashSet()) { it.id }
                                itemIds = if (allVisibleAdded) itemIds - visibleIds else itemIds + visibleIds
                            }
                        ) {
                            Text(stringResource(if (allVisibleAdded) Res.string.deselect_all else Res.string.select_all))
                        }
                    }
                }
                if (visible.isEmpty()) {
                    Text(
                        text = if (query.isNotBlank()) {
                            stringResource(Res.string.no_search_results, query.trim())
                        } else {
                            stringResource(
                                if (filter == MembershipFilter.ADDED) Res.string.supermarket_none_added else Res.string.supermarket_all_added
                            )
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 8.dp)
                    )
                }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    itemsIndexed(visible, key = { _, item -> item.id }) { index, item ->
                        MembershipRow(
                            item = item,
                            added = item.id in itemIds,
                            onToggle = { itemIds = if (item.id in itemIds) itemIds - item.id else itemIds + item.id },
                            index = index,
                            count = visible.size
                        )
                    }
                }
            }
        }
    }
}

private fun MembershipFilter.labelRes() = when (this) {
    MembershipFilter.ALL -> Res.string.filter_all_items
    MembershipFilter.ADDED -> Res.string.filter_added_items
    MembershipFilter.NOT_ADDED -> Res.string.filter_not_added_items
}

/** One item of the catalogue inside a rounded card, like the rows of a list; the whole row toggles. */
@Composable
private fun MembershipRow(item: Item, added: Boolean, onToggle: () -> Unit, index: Int, count: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = cardShape(index, count), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (index > 0) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Checkbox, onClick = onToggle)
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RoundCheck(checked = added, onCheckedChange = null)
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
            }
        }
    }
}
