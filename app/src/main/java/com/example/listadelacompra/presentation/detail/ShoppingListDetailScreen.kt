package com.example.listadelacompra.presentation.detail

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SortToggleButton
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.presentation.detail.components.ShoppingItemRow
import com.example.listadelacompra.ui.theme.DisplayFontFamily
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private sealed interface ItemDialogState {
    data object None : ItemDialogState
    data object Create : ItemDialogState
    data class Edit(val item: ShoppingItem) : ItemDialogState
    data class ConfirmRemove(val item: ShoppingItem) : ItemDialogState
}

@Composable
fun ShoppingListDetailScreen(
    listId: Long,
    listName: String,
    onBackClick: () -> Unit,
    viewModel: ShoppingListDetailViewModel = koinViewModel(parameters = { parametersOf(listId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ItemDialogState>(ItemDialogState.None) }
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialogState = ItemDialogState.Create },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_item_title)) },
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DetailHeader(
                listName = listName,
                uiState = uiState,
                onBackClick = onBackClick,
                onToggleSort = viewModel::toggleSortOrder,
                onToggleView = viewModel::toggleViewMode,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onCheckedFilterChange = viewModel::onCheckedFilterChange,
                onToggleCategory = viewModel::toggleCategoryFilter,
                onToggleAllChecked = viewModel::toggleAllChecked,
                onClearCategories = viewModel::clearCategoryFilter
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.items.isEmpty() && uiState.searchQuery.isNotBlank()) {
                    item(key = "no-results") { NoSearchResults(uiState.searchQuery) }
                } else if (uiState.items.isEmpty() && uiState.totalCount > 0) {
                    item(key = "no-filtered") { NoFilteredItems(uiState) }
                }
                if (uiState.viewMode == ViewMode.FLAT) {
                    itemsIndexed(uiState.items, key = { _, item -> item.id }) { index, item ->
                        ItemRow(item, index, uiState.items.size, viewModel) { dialogState = it }
                    }
                } else {
                    uiState.groups.forEachIndexed { groupIndex, group ->
                        item(key = "header-${group.category?.id}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 4.dp, top = if (groupIndex == 0) 4.dp else 18.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = group.category?.name ?: stringResource(R.string.category_none),
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 19.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = group.items.size.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        itemsIndexed(group.items, key = { _, item -> item.id }) { index, item ->
                            ItemRow(item, index, group.items.size, viewModel) { dialogState = it }
                        }
                    }
                }
            }
        }
    }

    when (val state = dialogState) {
        is ItemDialogState.None -> Unit

        is ItemDialogState.Create -> ItemSheet(
            title = stringResource(R.string.add_item_title),
            categories = uiState.categories,
            suggestions = uiState.suggestions,
            onConfirm = { input ->
                viewModel.addItem(input)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.Edit -> ItemSheet(
            title = stringResource(R.string.edit_item_title),
            initialName = state.item.name,
            initialQuantity = state.item.quantity.toString(),
            initialUnit = state.item.unit,
            categories = uiState.categories,
            initialCategoryId = state.item.categoryId,
            onConfirm = { input ->
                viewModel.updateItem(state.item.id, input)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.ConfirmRemove -> ConfirmSheet(
            title = stringResource(R.string.remove_item_title),
            message = stringResource(R.string.remove_item_message, state.item.name),
            confirmLabel = stringResource(R.string.remove),
            onConfirm = {
                viewModel.removeItem(state.item.id)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )
    }
}

@Composable
private fun DetailHeader(
    listName: String,
    uiState: ShoppingListDetailUiState,
    onBackClick: () -> Unit,
    onToggleSort: () -> Unit,
    onToggleView: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCheckedFilterChange: (CheckedFilter) -> Unit,
    onToggleCategory: (CategoryFilter) -> Unit,
    onToggleAllChecked: () -> Unit,
    onClearCategories: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBackClick)
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                SortToggleButton(uiState.sortOrder, onToggleSort)
                IconButton(onClick = onToggleView, colors = headerButtonColors()) {
                    Icon(
                        if (uiState.viewMode == ViewMode.FLAT) Icons.Filled.ViewAgenda else Icons.Filled.ViewList,
                        contentDescription = stringResource(
                            if (uiState.viewMode == ViewMode.FLAT) R.string.view_by_category else R.string.view_flat
                        )
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = listName,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (uiState.totalCount > 0) {
                val allChecked = uiState.checkedCount == uiState.totalCount
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Aligns with the checks of the item rows below, which start at the same inset.
                    RoundCheck(
                        checked = allChecked,
                        onCheckedChange = { onToggleAllChecked() },
                        contentDescription = stringResource(
                            if (allChecked) R.string.uncheck_all_items else R.string.check_all_items
                        ),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    LinearProgressIndicator(
                        progress = { uiState.checkedCount.toFloat() / uiState.totalCount },
                        color = colors.primary,
                        trackColor = colors.outlineVariant,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                    )
                    Text(
                        text = stringResource(R.string.list_progress, uiState.checkedCount, uiState.totalCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        SearchField(
            uiState.searchQuery,
            onSearchQueryChange,
            placeholder = stringResource(R.string.search_items_or_categories_hint)
        )
        if (uiState.totalCount > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CheckedFilter.entries.forEach { filter ->
                    FilterOptionChip(stringResource(filter.labelRes()), uiState.checkedFilter == filter) {
                        onCheckedFilterChange(filter)
                    }
                }
            }
        }
        // Filtering by category only makes sense when the items span more than one.
        val categoryOptions = uiState.filterCategories.size + if (uiState.hasUncategorized) 1 else 0
        if (categoryOptions > 1) {
            CategoryFilterRow(uiState, onToggleCategory, onClearCategories)
        }
    }
}

private fun CheckedFilter.labelRes() = when (this) {
    CheckedFilter.ALL -> R.string.filter_all_items
    CheckedFilter.PENDING -> R.string.filter_pending_items
    CheckedFilter.CHECKED -> R.string.filter_checked_items
}

/** Multi-choice chips, scrolling sideways when there are many categories. */
@Composable
private fun CategoryFilterRow(
    uiState: ShoppingListDetailUiState,
    onToggle: (CategoryFilter) -> Unit,
    onClear: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        FilterOptionChip(
            stringResource(R.string.filter_all_categories),
            uiState.categoryFilter.isEmpty(),
            onClear
        )
        uiState.filterCategories.forEach { category ->
            val filter = CategoryFilter.Of(category.id)
            FilterOptionChip(category.name, filter in uiState.categoryFilter) { onToggle(filter) }
        }
        if (uiState.hasUncategorized) {
            FilterOptionChip(
                stringResource(R.string.category_none),
                CategoryFilter.Uncategorized in uiState.categoryFilter
            ) { onToggle(CategoryFilter.Uncategorized) }
        }
    }
}

@Composable
private fun FilterOptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary
        ),
        modifier = Modifier.height(40.dp)
    )
}

@Composable
private fun NoFilteredItems(uiState: ShoppingListDetailUiState) {
    Text(
        text = stringResource(
            when {
                uiState.categoryFilter.isNotEmpty() -> R.string.no_filtered_items
                uiState.checkedFilter == CheckedFilter.CHECKED -> R.string.no_checked_items
                else -> R.string.no_pending_items
            }
        ),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 8.dp)
    )
}

@Composable
private fun ItemRow(
    item: ShoppingItem,
    index: Int,
    count: Int,
    viewModel: ShoppingListDetailViewModel,
    setDialog: (ItemDialogState) -> Unit
) {
    ShoppingItemRow(
        item = item,
        onCheckedChange = { checked -> viewModel.toggleChecked(item.id, checked) },
        onClick = { setDialog(ItemDialogState.Edit(item)) },
        onRemoveClick = { setDialog(ItemDialogState.ConfirmRemove(item)) },
        shape = cardShape(index, count),
        showDivider = index > 0
    )
}
