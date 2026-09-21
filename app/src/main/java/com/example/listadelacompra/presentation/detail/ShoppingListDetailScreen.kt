package com.example.listadelacompra.presentation.detail

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.ShoppingItem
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
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { dialogState = ItemDialogState.Create }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.create))
            }
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.padding(innerPadding)) {
            items(uiState.items, key = { it.id }) { item ->
                ShoppingItemRow(
                    item = item,
                    onCheckedChange = { checked -> viewModel.toggleChecked(item.id, checked) },
                    onClick = { dialogState = ItemDialogState.Edit(item) },
                    onDeleteClick = { dialogState = ItemDialogState.ConfirmDelete(item) }
                )
            }
        }
    }

    when (val state = dialogState) {
        is ItemDialogState.None -> Unit

        is ItemDialogState.Create -> ItemDialog(
            title = stringResource(R.string.add_item_title),
            onConfirm = { name, quantity, unit ->
                viewModel.addItem(name, quantity, unit)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.Edit -> ItemDialog(
            title = stringResource(R.string.edit_item_title),
            initialName = state.item.name,
            initialQuantity = state.item.quantity.toString(),
            initialUnit = state.item.unit,
            onConfirm = { name, quantity, unit ->
                viewModel.updateItem(state.item.id, name, quantity, unit)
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
