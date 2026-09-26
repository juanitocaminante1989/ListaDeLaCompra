package com.example.listadelacompra.presentation.lists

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
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.lists.components.ShoppingListRow
import org.koin.androidx.compose.koinViewModel

private sealed interface ListDialogState {
    data object None : ListDialogState
    data object Create : ListDialogState
    data class Edit(val shoppingList: ShoppingList) : ListDialogState
    data class ConfirmDelete(val shoppingList: ShoppingList) : ListDialogState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListsScreen(
    onBackClick: () -> Unit,
    onListClick: (Long, String) -> Unit,
    viewModel: ShoppingListsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ListDialogState>(ListDialogState.None) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shopping_lists_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { dialogState = ListDialogState.Create }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.create))
            }
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.padding(innerPadding)) {
            items(uiState.shoppingLists, key = { it.id }) { shoppingList ->
                ShoppingListRow(
                    shoppingList = shoppingList,
                    onClick = { onListClick(shoppingList.id, shoppingList.name) },
                    onEditClick = { dialogState = ListDialogState.Edit(shoppingList) },
                    onDeleteClick = { dialogState = ListDialogState.ConfirmDelete(shoppingList) }
                )
            }
        }
    }

    when (val state = dialogState) {
        is ListDialogState.None -> Unit

        is ListDialogState.Create -> TextFieldSheet(
            title = stringResource(R.string.create_list_title),
            label = stringResource(R.string.list_name_hint),
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                viewModel.createList(name) { id -> onListClick(id, name) }
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.Edit -> TextFieldSheet(
            title = stringResource(R.string.edit_list_title),
            label = stringResource(R.string.list_name_hint),
            confirmLabel = stringResource(R.string.accept),
            initialValue = state.shoppingList.name,
            onConfirm = { name ->
                viewModel.renameList(state.shoppingList.id, name)
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.ConfirmDelete -> ConfirmSheet(
            title = stringResource(R.string.delete_list_title),
            message = stringResource(R.string.delete_list_message, state.shoppingList.name),
            onConfirm = {
                viewModel.deleteList(state.shoppingList.id)
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )
    }
}
