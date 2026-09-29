package com.example.listadelacompra.presentation.items

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SortToggleButton
import com.example.listadelacompra.presentation.common.cardShape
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
                onToggleSort = viewModel::toggleSortOrder,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onListFilterChange = viewModel::onListFilterChange
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.entries.isEmpty() && uiState.searchQuery.isNotBlank()) {
                    item(key = "no-results") { NoSearchResults(uiState.searchQuery) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemsHeader(
    uiState: AllItemsUiState,
    onBackClick: () -> Unit,
    onToggleSort: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onListFilterChange: (ListFilter) -> Unit
) {
    Column(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBackClick)
            SortToggleButton(uiState.sortOrder, onToggleSort)
        }
        ScreenTitle(
            title = stringResource(Res.string.items_title),
            subtitle = stringResource(
                Res.string.items_summary,
                pluralStringResource(Res.plurals.item_count, uiState.totalCount, uiState.totalCount),
                pluralStringResource(Res.plurals.home_list_count, uiState.listCount, uiState.listCount)
            )
        )
        SearchField(uiState.searchQuery, onSearchQueryChange)
        // Filtering only makes sense when there is more than one group of items to choose from.
        val filterOptions = uiState.lists.size + if (uiState.hasItemsWithoutList) 1 else 0
        if (filterOptions > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListFilterChip(stringResource(Res.string.all_lists_filter), uiState.listFilter == ListFilter.All) {
                    onListFilterChange(ListFilter.All)
                }
                uiState.lists.forEach { list ->
                    val filter = ListFilter.Of(list.id)
                    ListFilterChip(list.name, uiState.listFilter == filter) { onListFilterChange(filter) }
                }
                if (uiState.hasItemsWithoutList) {
                    ListFilterChip(stringResource(Res.string.list_none), uiState.listFilter == ListFilter.NoList) {
                        onListFilterChange(ListFilter.NoList)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary
        ),
        modifier = Modifier.height(40.dp)
    )
}
