package com.example.listadelacompra.presentation.lists

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.listadelacompra.R
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.ConfirmDialog
import com.example.listadelacompra.presentation.common.TextFieldDialog
import com.example.listadelacompra.presentation.lists.components.AppDrawerContent
import com.example.listadelacompra.presentation.lists.components.ShoppingListRow
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private sealed interface ListDialogState {
    data object None : ListDialogState
    data object ChooseCreateType : ListDialogState
    data object Create : ListDialogState
    data object CreateCategory : ListDialogState
    data class Edit(val shoppingList: ShoppingList) : ListDialogState
    data class ConfirmDelete(val shoppingList: ShoppingList) : ListDialogState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListsScreen(
    onListClick: (Long, String) -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: ShoppingListsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ListDialogState>(ListDialogState.None) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                onSettingsClick = {
                    coroutineScope.launch { drawerState.close() }
                    onSettingsClick()
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.shopping_lists_title)) },
                    navigationIcon = {
                        IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.open_menu))
                        }
                    }
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { dialogState = ListDialogState.ChooseCreateType }) {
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
    }

    when (val state = dialogState) {
        is ListDialogState.None -> Unit

        is ListDialogState.ChooseCreateType -> AlertDialog(
            onDismissRequest = { dialogState = ListDialogState.None },
            title = { Text(stringResource(R.string.create_choose_title)) },
            text = {
                Column {
                    TextButton(onClick = { dialogState = ListDialogState.Create }) {
                        Text(stringResource(R.string.create_option_list))
                    }
                    TextButton(onClick = { dialogState = ListDialogState.CreateCategory }) {
                        Text(stringResource(R.string.create_option_category))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { dialogState = ListDialogState.None }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )

        is ListDialogState.CreateCategory -> TextFieldDialog(
            title = stringResource(R.string.create_category_title),
            label = stringResource(R.string.category_name_hint),
            onConfirm = { name ->
                viewModel.createCategory(name)
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.Create -> TextFieldDialog(
            title = stringResource(R.string.create_list_title),
            label = stringResource(R.string.list_name_hint),
            onConfirm = { name ->
                viewModel.createList(name) { id -> onListClick(id, name) }
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.Edit -> TextFieldDialog(
            title = stringResource(R.string.edit_list_title),
            label = stringResource(R.string.list_name_hint),
            initialValue = state.shoppingList.name,
            onConfirm = { name ->
                viewModel.renameList(state.shoppingList.id, name)
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.ConfirmDelete -> ConfirmDialog(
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
