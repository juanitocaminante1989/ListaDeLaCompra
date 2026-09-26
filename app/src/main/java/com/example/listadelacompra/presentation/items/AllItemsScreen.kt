package com.example.listadelacompra.presentation.items

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.presentation.common.ConfirmDialog
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.presentation.detail.components.ItemDialog
import com.example.listadelacompra.presentation.items.components.ItemEntryRow
import org.koin.androidx.compose.koinViewModel

private sealed interface EntryDialogState {
    data object None : EntryDialogState
    data class Edit(val item: ShoppingItem) : EntryDialogState
    data class ConfirmDelete(val item: ShoppingItem) : EntryDialogState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllItemsScreen(
    onBackClick: () -> Unit,
    viewModel: AllItemsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<EntryDialogState>(EntryDialogState.None) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.items_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleSortOrder) {
                        Icon(
                            Icons.Filled.SortByAlpha,
                            contentDescription = stringResource(
                                if (uiState.sortOrder == SortOrder.ASCENDING) R.string.sort_descending
                                else R.string.sort_ascending
                            )
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_items_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.clear_search))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn {
                items(uiState.entries, key = { it.item.id }) { entry ->
                    ItemEntryRow(
                        entry = entry,
                        onClick = { dialogState = EntryDialogState.Edit(entry.item) },
                        onDeleteClick = { dialogState = EntryDialogState.ConfirmDelete(entry.item) }
                    )
                }
            }
        }
    }

    when (val state = dialogState) {
        is EntryDialogState.None -> Unit

        is EntryDialogState.Edit -> ItemDialog(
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
