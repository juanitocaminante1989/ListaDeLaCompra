package com.example.listadelacompra.presentation.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.presentation.common.ConfirmDialog
import com.example.listadelacompra.presentation.detail.components.ItemDialog
import com.example.listadelacompra.presentation.detail.components.ShoppingItemRow
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

private sealed interface ItemDialogState {
    data object None : ItemDialogState
    data object Create : ItemDialogState
    data class Edit(val item: ShoppingItem) : ItemDialogState
    data class ConfirmDelete(val item: ShoppingItem) : ItemDialogState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListDetailScreen(
    listId: Long,
    listName: String,
    onBackClick: () -> Unit,
    viewModel: ShoppingListDetailViewModel = koinViewModel(parameters = { parametersOf(listId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ItemDialogState>(ItemDialogState.None) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(listName) },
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
                    IconButton(onClick = viewModel::toggleViewMode) {
                        Icon(
                            if (uiState.viewMode == ViewMode.FLAT) Icons.Filled.ViewAgenda else Icons.Filled.ViewList,
                            contentDescription = stringResource(
                                if (uiState.viewMode == ViewMode.FLAT) R.string.view_by_category
                                else R.string.view_flat
                            )
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { dialogState = ItemDialogState.Create }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.create))
            }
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
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                if (uiState.viewMode == ViewMode.FLAT) {
                    items(uiState.items, key = { it.id }) { item -> ItemRow(item, viewModel) { dialogState = it } }
                } else {
                    uiState.groups.forEach { group ->
                        item(key = "header-${group.category?.id}") {
                            Text(
                                text = group.category?.name ?: stringResource(R.string.category_none),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        items(group.items, key = { it.id }) { item -> ItemRow(item, viewModel) { dialogState = it } }
                    }
                }
            }
        }
    }

    when (val state = dialogState) {
        is ItemDialogState.None -> Unit

        is ItemDialogState.Create -> ItemDialog(
            title = stringResource(R.string.add_item_title),
            categories = uiState.categories,
            onConfirm = { name, quantity, unit, categoryId ->
                viewModel.addItem(name, quantity, unit, categoryId)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.Edit -> ItemDialog(
            title = stringResource(R.string.edit_item_title),
            initialName = state.item.name,
            initialQuantity = state.item.quantity.toString(),
            initialUnit = state.item.unit,
            categories = uiState.categories,
            initialCategoryId = state.item.categoryId,
            onConfirm = { name, quantity, unit, categoryId ->
                viewModel.updateItem(state.item.id, name, quantity, unit, categoryId)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.ConfirmDelete -> ConfirmDialog(
            title = stringResource(R.string.delete_item_title),
            message = stringResource(R.string.delete_item_message, state.item.name),
            onConfirm = {
                viewModel.deleteItem(state.item.id)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )
    }
}

@Composable
private fun ItemRow(
    item: ShoppingItem,
    viewModel: ShoppingListDetailViewModel,
    setDialog: (ItemDialogState) -> Unit
) {
    ShoppingItemRow(
        item = item,
        onCheckedChange = { checked -> viewModel.toggleChecked(item.id, checked) },
        onClick = { setDialog(ItemDialogState.Edit(item)) },
        onDeleteClick = { setDialog(ItemDialogState.ConfirmDelete(item)) }
    )
}
