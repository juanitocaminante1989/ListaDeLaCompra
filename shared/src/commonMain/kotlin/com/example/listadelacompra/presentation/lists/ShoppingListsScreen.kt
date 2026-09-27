package com.example.listadelacompra.presentation.lists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.lists.components.ShoppingListRow
import org.koin.compose.viewmodel.koinViewModel

private sealed interface ListDialogState {
    data object None : ListDialogState
    data object Create : ListDialogState
    data class Edit(val shoppingList: ShoppingList) : ListDialogState
    data class ConfirmDelete(val shoppingList: ShoppingList) : ListDialogState
}

@Composable
fun ShoppingListsScreen(
    onBackClick: () -> Unit,
    onListClick: (Long, String) -> Unit,
    viewModel: ShoppingListsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ListDialogState>(ListDialogState.None) }
    val colors = MaterialTheme.colorScheme
    val lists = uiState.shoppingLists

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { dialogState = ListDialogState.Create },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.create_list_title)) },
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
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BackButton(onBackClick)
                ScreenTitle(
                    title = stringResource(Res.string.shopping_lists_title),
                    subtitle = pluralStringResource(Res.plurals.home_list_count, lists.size, lists.size)
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(lists, key = { _, entry -> entry.shoppingList.id }) { index, entry ->
                    val shoppingList = entry.shoppingList
                    ShoppingListRow(
                        entry = entry,
                        onClick = { onListClick(shoppingList.id, shoppingList.name) },
                        onEditClick = { dialogState = ListDialogState.Edit(shoppingList) },
                        onDeleteClick = { dialogState = ListDialogState.ConfirmDelete(shoppingList) },
                        shape = cardShape(index, lists.size),
                        showDivider = index > 0
                    )
                }
            }
        }
    }

    when (val state = dialogState) {
        is ListDialogState.None -> Unit

        is ListDialogState.Create -> TextFieldSheet(
            title = stringResource(Res.string.create_list_title),
            label = stringResource(Res.string.list_name_hint),
            confirmLabel = stringResource(Res.string.create),
            onConfirm = { name ->
                viewModel.createList(name) { id -> onListClick(id, name) }
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.Edit -> TextFieldSheet(
            title = stringResource(Res.string.edit_list_title),
            label = stringResource(Res.string.list_name_hint),
            confirmLabel = stringResource(Res.string.accept),
            initialValue = state.shoppingList.name,
            onConfirm = { name ->
                viewModel.renameList(state.shoppingList.id, name)
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )

        is ListDialogState.ConfirmDelete -> ConfirmSheet(
            title = stringResource(Res.string.delete_list_title),
            message = stringResource(Res.string.delete_list_message, state.shoppingList.name),
            onConfirm = {
                viewModel.deleteList(state.shoppingList.id)
                dialogState = ListDialogState.None
            },
            onDismiss = { dialogState = ListDialogState.None }
        )
    }
}
