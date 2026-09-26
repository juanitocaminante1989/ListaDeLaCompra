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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmDialog
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SortToggleButton
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.items.components.ItemEntryRow
import org.koin.androidx.compose.koinViewModel

private sealed interface EntryDialogState {
    data object None : EntryDialogState
    data class Edit(val item: ShoppingItem) : EntryDialogState
    data class ConfirmDelete(val item: ShoppingItem) : EntryDialogState
}

@Composable
fun AllItemsScreen(
    onBackClick: () -> Unit,
    viewModel: AllItemsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<EntryDialogState>(EntryDialogState.None) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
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
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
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
                        showDivider = index > 0,
                        showList = uiState.listFilter == null
                    )
                }
            }
        }
    }

    when (val state = dialogState) {
        is EntryDialogState.None -> Unit

        is EntryDialogState.Edit -> ItemSheet(
            title = stringResource(R.string.edit_item_title),
            initialName = state.item.name,
            initialQuantity = state.item.quantity.toString(),
            initialUnit = state.item.unit,
            categories = uiState.categories,
            initialCategoryId = state.item.categoryId,
            onConfirm = { name, quantity, unit, categoryId ->
                viewModel.updateItem(state.item.id, name, quantity, unit, categoryId)
                dialogState = EntryDialogState.None
            },
            onDismiss = { dialogState = EntryDialogState.None }
        )

        is EntryDialogState.ConfirmDelete -> ConfirmDialog(
            title = stringResource(R.string.delete_item_title),
            message = stringResource(R.string.delete_item_message, state.item.name),
            onConfirm = {
                viewModel.deleteItem(state.item.id)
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
    onListFilterChange: (Long?) -> Unit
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
            title = stringResource(R.string.items_title),
            subtitle = stringResource(
                R.string.items_summary,
                pluralStringResource(R.plurals.item_count, uiState.totalCount, uiState.totalCount),
                pluralStringResource(R.plurals.home_list_count, uiState.listCount, uiState.listCount)
            )
        )
        SearchField(uiState.searchQuery, onSearchQueryChange)
        // Filtering only makes sense when items come from more than one list.
        if (uiState.lists.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ListFilterChip(stringResource(R.string.all_lists_filter), uiState.listFilter == null) {
                    onListFilterChange(null)
                }
                uiState.lists.forEach { list ->
                    ListFilterChip(list.name, uiState.listFilter == list.id) { onListFilterChange(list.id) }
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
