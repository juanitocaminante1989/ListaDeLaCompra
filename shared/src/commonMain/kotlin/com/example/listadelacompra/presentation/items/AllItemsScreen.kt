package com.example.listadelacompra.presentation.items

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.FiltersButton
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.detail.CategoryFilter
import com.example.listadelacompra.presentation.detail.SupermarketFilter
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.items.components.ItemEntryRow
import org.koin.compose.viewmodel.koinViewModel

private sealed interface EntryDialogState {
    data object None : EntryDialogState
    data object Create : EntryDialogState
    data class Edit(val item: Item) : EntryDialogState
    data class ConfirmDelete(val item: Item) : EntryDialogState
}

@Composable
fun AllItemsScreen(
    onBackClick: () -> Unit,
    viewModel: AllItemsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<EntryDialogState>(EntryDialogState.None) }

    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialogState = EntryDialogState.Create },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.add_item_title)) },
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
            ItemsHeader(
                uiState = uiState,
                onBackClick = onBackClick,
                onSortChange = viewModel::onSortChange,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onListFilterChange = viewModel::onListFilterChange,
                onToggleCategory = viewModel::toggleCategoryFilter,
                onClearCategories = viewModel::clearCategoryFilter,
                onToggleSupermarket = viewModel::toggleSupermarketFilter,
                onClearSupermarkets = viewModel::clearSupermarketFilter,
                onToggleFilters = viewModel::toggleFiltersVisible
            )
            LazyColumn(
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 4.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.entries.isEmpty() && uiState.searchQuery.isNotBlank()) {
                    item(key = "no-results") { NoSearchResults(uiState.searchQuery) }
                } else if (uiState.entries.isEmpty() && uiState.hasActiveFilters) {
                    item(key = "no-filtered") { NoFilteredItems(viewModel::clearFilters) }
                }
                itemsIndexed(uiState.entries, key = { _, entry -> entry.item.id }) { index, entry ->
                    ItemEntryRow(
                        entry = entry,
                        onClick = { dialogState = EntryDialogState.Edit(entry.item) },
                        onDeleteClick = { dialogState = EntryDialogState.ConfirmDelete(entry.item) },
                        shape = cardShape(index, uiState.entries.size),
                        showDivider = index > 0
                    )
                }
            }
        }
    }

    when (val state = dialogState) {
        is EntryDialogState.None -> Unit

        is EntryDialogState.Create -> ItemSheet(
            title = stringResource(Res.string.add_item_title),
            categories = uiState.categories,
            showQuantity = false,
            lists = uiState.allLists,
            supermarkets = uiState.supermarkets,
            onConfirm = { input ->
                viewModel.create(input)
                dialogState = EntryDialogState.None
            },
            onDismiss = { dialogState = EntryDialogState.None }
        )

        is EntryDialogState.Edit -> ItemSheet(
            title = stringResource(Res.string.edit_item_title),
            initialName = state.item.name,
            initialUnit = state.item.unit,
            categories = uiState.categories,
            initialCategoryId = state.item.categoryId,
            showQuantity = false,
            lists = uiState.allLists,
            initialListIds = state.item.listIds,
            supermarkets = uiState.supermarkets,
            initialSupermarketIds = state.item.supermarketIds,
            onConfirm = { input ->
                viewModel.update(state.item.id, input)
                dialogState = EntryDialogState.None
            },
            onDismiss = { dialogState = EntryDialogState.None }
        )

        is EntryDialogState.ConfirmDelete -> ConfirmSheet(
            title = stringResource(Res.string.delete_item_title),
            message = stringResource(
                if (state.item.listIds.isEmpty()) Res.string.delete_item_message else Res.string.delete_item_in_lists_message,
                state.item.name
            ),
            onConfirm = {
                viewModel.delete(state.item.id)
                dialogState = EntryDialogState.None
            },
            onDismiss = { dialogState = EntryDialogState.None }
        )
    }
}

private val ScreenPadding = 20.dp

@Composable
private fun ItemsHeader(
    uiState: AllItemsUiState,
    onBackClick: () -> Unit,
    onSortChange: (ItemSort) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onListFilterChange: (ListFilter) -> Unit,
    onToggleCategory: (CategoryFilter) -> Unit,
    onClearCategories: () -> Unit,
    onToggleSupermarket: (SupermarketFilter) -> Unit,
    onClearSupermarkets: () -> Unit,
    onToggleFilters: () -> Unit
) {
    // Each filter only shows when there is more than one option to choose from.
    val listOptions = uiState.lists.size + if (uiState.hasItemsWithoutList) 1 else 0
    val categoryOptions = uiState.filterCategories.size + if (uiState.hasUncategorized) 1 else 0
    val supermarketOptions = uiState.filterSupermarkets.size + if (uiState.hasWithoutSupermarket) 1 else 0
    val hasFilters = listOptions > 1 || categoryOptions > 1 || supermarketOptions > 1
    // Padding goes on each child so the chip rows can scroll up to the screen edges.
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
            BackButton(onBackClick)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasFilters) {
                    FiltersButton(uiState.filtersVisible, uiState.activeFilterCount, onToggleFilters)
                }
                SortMenuButton(uiState.sort, onSortChange)
            }
        }
        Box(modifier = Modifier.padding(horizontal = ScreenPadding)) {
            ScreenTitle(
                title = stringResource(Res.string.items_title),
                subtitle = stringResource(
                    Res.string.items_summary,
                    pluralStringResource(Res.plurals.item_count, uiState.totalCount, uiState.totalCount),
                    pluralStringResource(Res.plurals.home_list_count, uiState.listCount, uiState.listCount)
                )
            )
        }
        SearchField(uiState.searchQuery, onSearchQueryChange, modifier = Modifier.padding(horizontal = ScreenPadding))
        AnimatedVisibility(
            visible = hasFilters && uiState.filtersVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (listOptions > 1) ListFilterRow(uiState, onListFilterChange)
                if (categoryOptions > 1) CategoryFilterRow(uiState, onToggleCategory, onClearCategories)
                if (supermarketOptions > 1) SupermarketFilterRow(uiState, onToggleSupermarket, onClearSupermarkets)
            }
        }
    }
}

/** Pill showing the current order; tapping it opens the menu to pick another one. */
@Composable
private fun SortMenuButton(sort: ItemSort, onSortChange: (ItemSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer,
            contentColor = colors.onSurface,
            modifier = Modifier.height(48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = stringResource(Res.string.sort_by))
                Text(stringResource(sort.shortLabelRes()), style = MaterialTheme.typography.labelLarge)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ItemSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes())) },
                    onClick = {
                        onSortChange(option)
                        expanded = false
                    },
                    trailingIcon = if (option == sort) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

private fun ItemSort.labelRes() = when (this) {
    ItemSort.NAME_ASCENDING -> Res.string.sort_name_ascending
    ItemSort.NAME_DESCENDING -> Res.string.sort_name_descending
    ItemSort.NEWEST_FIRST -> Res.string.sort_newest_first
    ItemSort.OLDEST_FIRST -> Res.string.sort_oldest_first
}

private fun ItemSort.shortLabelRes() = when (this) {
    ItemSort.NAME_ASCENDING -> Res.string.sort_short_ascending
    ItemSort.NAME_DESCENDING -> Res.string.sort_short_descending
    ItemSort.NEWEST_FIRST -> Res.string.sort_short_newest
    ItemSort.OLDEST_FIRST -> Res.string.sort_short_oldest
}

/** Single-choice chips: every item, those of one list or those in no list. */
@Composable
private fun ListFilterRow(uiState: AllItemsUiState, onChange: (ListFilter) -> Unit) {
    FilterChipRow {
        FilterOptionChip(stringResource(Res.string.all_lists_filter), uiState.listFilter == ListFilter.All) {
            onChange(ListFilter.All)
        }
        uiState.lists.forEach { list ->
            val filter = ListFilter.Of(list.id)
            FilterOptionChip(list.name, uiState.listFilter == filter) { onChange(filter) }
        }
        if (uiState.hasItemsWithoutList) {
            FilterOptionChip(stringResource(Res.string.list_none), uiState.listFilter == ListFilter.NoList) {
                onChange(ListFilter.NoList)
            }
        }
    }
}

/** Multi-choice chips, like the category filter of a list; selected ones show a check. */
@Composable
private fun CategoryFilterRow(
    uiState: AllItemsUiState,
    onToggle: (CategoryFilter) -> Unit,
    onClear: () -> Unit
) {
    FilterChipRow {
        FilterOptionChip(
            stringResource(Res.string.filter_all_categories),
            uiState.categoryFilter.isEmpty(),
            onClick = onClear
        )
        uiState.filterCategories.forEach { category ->
            val filter = CategoryFilter.Of(category.id)
            FilterOptionChip(category.name, filter in uiState.categoryFilter, showCheck = true) { onToggle(filter) }
        }
        if (uiState.hasUncategorized) {
            FilterOptionChip(
                stringResource(Res.string.category_none),
                CategoryFilter.Uncategorized in uiState.categoryFilter,
                showCheck = true
            ) { onToggle(CategoryFilter.Uncategorized) }
        }
    }
}

/** Multi-choice chips to see what can be bought in the chosen supermarkets. */
@Composable
private fun SupermarketFilterRow(
    uiState: AllItemsUiState,
    onToggle: (SupermarketFilter) -> Unit,
    onClear: () -> Unit
) {
    FilterChipRow {
        FilterOptionChip(
            stringResource(Res.string.filter_all_supermarkets),
            uiState.supermarketFilter.isEmpty(),
            onClick = onClear
        )
        uiState.filterSupermarkets.forEach { supermarket ->
            val filter = SupermarketFilter.Of(supermarket.id)
            FilterOptionChip(supermarket.name, filter in uiState.supermarketFilter, showCheck = true) { onToggle(filter) }
        }
        if (uiState.hasWithoutSupermarket) {
            FilterOptionChip(
                stringResource(Res.string.supermarket_none),
                SupermarketFilter.NoSupermarket in uiState.supermarketFilter,
                showCheck = true
            ) { onToggle(SupermarketFilter.NoSupermarket) }
        }
    }
}

/** Row of chips that scrolls sideways when they don't fit. */
@Composable
private fun FilterChipRow(content: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding)
    ) {
        content()
    }
}

@Composable
private fun NoFilteredItems(onClearFilters: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 8.dp)
    ) {
        Text(
            text = stringResource(Res.string.no_items_match_filters),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(
            onClick = onClearFilters,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface
            )
        ) {
            Text(stringResource(Res.string.clear_filters))
        }
    }
}
