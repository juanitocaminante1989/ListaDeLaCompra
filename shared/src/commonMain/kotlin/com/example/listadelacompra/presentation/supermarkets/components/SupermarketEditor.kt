package com.example.listadelacompra.presentation.supermarkets.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.FiltersButton
import com.example.listadelacompra.presentation.common.GroupHeader
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SheetButtons
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.presentation.detail.components.labelRes
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/** Which items of the catalogue the supermarket editor shows. */
private enum class MembershipFilter { ALL, ADDED, NOT_ADDED }

/** Items of one category in the editor; [category] is null for items without category. */
private data class ItemGroup(val category: Category?, val items: List<Item>, val addedCount: Int, val totalCount: Int)

private val ScreenPadding = 20.dp

/**
 * Full screen to create or edit a supermarket, laid out like the other collection screens: close
 * and filters on top, the title, the name, how many items it sells, the search and the folding
 * filter chips, then every item grouped by category with the round check of a list (checked means
 * the supermarket has it). Cancel and confirm stay fixed at the bottom.
 */
@Composable
fun SupermarketEditor(
    title: String,
    confirmLabel: String,
    items: List<Item>,
    categories: List<Category>,
    initialName: String = "",
    initialItemIds: Set<Long> = emptySet(),
    onConfirm: (name: String, itemIds: Set<Long>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var itemIds by remember { mutableStateOf(initialItemIds) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(MembershipFilter.ALL) }
    var filtersVisible by remember { mutableStateOf(false) }
    var collapsed by remember { mutableStateOf(emptySet<Long?>()) }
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
    // Categories come sorted by name; items without category (or with a deleted one) go last.
    val groups = remember(visible, items, categories, itemIds) {
        val categoryIds = categories.mapTo(HashSet()) { it.id }
        fun Item.groupId() = categoryId?.takeIf { it in categoryIds }
        val visibleByGroup = visible.groupBy { it.groupId() }
        val allByGroup = items.groupBy { it.groupId() }
        fun group(category: Category?, groupItems: List<Item>): ItemGroup {
            val all = allByGroup[category?.id].orEmpty()
            return ItemGroup(category, groupItems, all.count { it.id in itemIds }, all.size)
        }
        categories.mapNotNull { category -> visibleByGroup[category.id]?.let { group(category, it) } } +
            listOfNotNull(visibleByGroup[null]?.let { group(null, it) })
    }
    val addedCount = items.count { it.id in itemIds }
    val allVisibleAdded = visible.isNotEmpty() && visible.all { it.id in itemIds }
    val toggle = { item: Item -> itemIds = if (item.id in itemIds) itemIds - item.id else itemIds + item.id }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.safeDrawingPadding()) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item(key = "header") {
                        EditorHeader(
                            title = title,
                            name = name,
                            onNameChange = { name = it },
                            showItemTools = items.isNotEmpty(),
                            addedCount = addedCount,
                            totalCount = items.size,
                            allVisibleAdded = allVisibleAdded,
                            canToggleVisible = visible.isNotEmpty(),
                            onToggleVisible = {
                                val visibleIds = visible.mapTo(HashSet()) { it.id }
                                itemIds = if (allVisibleAdded) itemIds - visibleIds else itemIds + visibleIds
                            },
                            query = query,
                            onQueryChange = { query = it },
                            filter = filter,
                            onFilterChange = { filter = it },
                            filtersVisible = filtersVisible,
                            onToggleFilters = { filtersVisible = !filtersVisible },
                            onDismiss = onDismiss
                        )
                    }
                    if (items.isEmpty()) {
                        item(key = "no-items") { EmptyMessage(stringResource(Res.string.supermarket_no_items_created)) }
                    } else if (visible.isEmpty()) {
                        item(key = "no-visible") {
                            EmptyMessage(
                                if (query.isNotBlank()) {
                                    stringResource(Res.string.no_search_results, query.trim())
                                } else {
                                    stringResource(
                                        if (filter == MembershipFilter.ADDED) Res.string.supermarket_none_added else Res.string.supermarket_all_added
                                    )
                                }
                            )
                        }
                    }
                    // Group headers only help when the items span more than one category.
                    val showHeaders = groups.size > 1
                    groups.forEachIndexed { groupIndex, group ->
                        val groupId = group.category?.id
                        val expanded = !showHeaders || groupId !in collapsed
                        if (showHeaders) {
                            item(key = "header-$groupId") {
                                GroupHeader(
                                    title = group.category?.name ?: stringResource(Res.string.category_none),
                                    progress = stringResource(Res.string.list_progress, group.addedCount, group.totalCount),
                                    isFirst = groupIndex == 0,
                                    expanded = expanded,
                                    onToggle = { collapsed = if (groupId in collapsed) collapsed - groupId else collapsed + groupId },
                                    modifier = Modifier
                                        .padding(horizontal = ScreenPadding)
                                        .animateItem()
                                )
                            }
                        }
                        if (expanded) {
                            itemsIndexed(group.items, key = { _, item -> item.id }) { index, item ->
                                ListRow(
                                    title = item.name,
                                    shape = cardShape(index, group.items.size),
                                    showDivider = index > 0,
                                    onClick = { toggle(item) },
                                    onClickRole = Role.Checkbox,
                                    meta = stringResource(item.unit.labelRes()),
                                    leading = { RoundCheck(checked = item.id in itemIds, onCheckedChange = null) },
                                    modifier = Modifier
                                        .padding(horizontal = ScreenPadding)
                                        .animateItem()
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.outlineVariant)
                Column(modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 16.dp)) {
                    SheetButtons(
                        confirmLabel = confirmLabel,
                        onConfirm = { onConfirm(name.trim(), itemIds) },
                        onDismiss = onDismiss,
                        confirmEnabled = name.isNotBlank()
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorHeader(
    title: String,
    name: String,
    onNameChange: (String) -> Unit,
    showItemTools: Boolean,
    addedCount: Int,
    totalCount: Int,
    allVisibleAdded: Boolean,
    canToggleVisible: Boolean,
    onToggleVisible: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    filter: MembershipFilter,
    onFilterChange: (MembershipFilter) -> Unit,
    filtersVisible: Boolean,
    onToggleFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // Padding goes on each child so the chip row can scroll up to the screen edges.
    Column(
        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss, colors = headerButtonColors(), shape = HeaderButtonShape) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.close))
            }
            if (showItemTools) {
                FiltersButton(filtersVisible, if (filter != MembershipFilter.ALL) 1 else 0, onToggleFilters)
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenTitle(title = title)
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(Res.string.supermarket_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerLowest,
                    unfocusedContainerColor = colors.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (showItemTools) {
                ItemsSoldCard(addedCount, totalCount, allVisibleAdded, canToggleVisible, onToggleVisible)
            }
        }
        if (showItemTools) {
            SearchField(query, onQueryChange, modifier = Modifier.padding(horizontal = ScreenPadding))
            AnimatedVisibility(
                visible = filtersVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                FilterChipRow(ScreenPadding) {
                    MembershipFilter.entries.forEach { option ->
                        val count = when (option) {
                            MembershipFilter.ALL -> totalCount
                            MembershipFilter.ADDED -> addedCount
                            MembershipFilter.NOT_ADDED -> totalCount - addedCount
                        }
                        FilterOptionChip(stringResource(option.labelRes()), filter == option, count = count) {
                            onFilterChange(option)
                        }
                    }
                }
            }
        }
    }
}

/**
 * How many items the supermarket sells, like the progress card of a list, with the shortcut that
 * adds (or removes) every item shown by the search and filter.
 */
@Composable
private fun ItemsSoldCard(
    addedCount: Int,
    totalCount: Int,
    allVisibleAdded: Boolean,
    canToggleVisible: Boolean,
    onToggleVisible: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.supermarket_items_sold),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(Res.string.list_progress, addedCount, totalCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { if (totalCount == 0) 0f else addedCount.toFloat() / totalCount },
                    color = colors.primary,
                    trackColor = colors.outlineVariant,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }
            TextButton(onClick = onToggleVisible, enabled = canToggleVisible) {
                Text(stringResource(if (allVisibleAdded) Res.string.deselect_all else Res.string.select_all))
            }
        }
    }
}

@Composable
private fun EmptyMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 28.dp)
    )
}

private fun MembershipFilter.labelRes() = when (this) {
    MembershipFilter.ALL -> Res.string.filter_all_items
    MembershipFilter.ADDED -> Res.string.filter_added_items
    MembershipFilter.NOT_ADDED -> Res.string.filter_not_added_items
}
