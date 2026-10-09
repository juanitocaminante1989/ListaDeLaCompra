package com.example.listadelacompra.presentation.lists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.lists.components.PendingItemLine
import com.example.listadelacompra.presentation.lists.components.ShoppingListRow
import org.koin.compose.viewmodel.koinViewModel

private sealed interface ListDialogState {
    data object None : ListDialogState
    data object Create : ListDialogState
    data class Edit(val shoppingList: ShoppingList) : ListDialogState
    data class ConfirmDelete(val shoppingList: ShoppingList) : ListDialogState
    data class PendingItems(val listId: Long) : ListDialogState
}

@Composable
fun ShoppingListsTab(
    onMenuClick: () -> Unit,
    creating: Boolean,
    onCreatingHandled: () -> Unit,
    modifier: Modifier = Modifier,
    onListClick: (Long, String) -> Unit,
    viewModel: ShoppingListsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ListDialogState>(ListDialogState.None) }
    val colors = MaterialTheme.colorScheme
    val lists = uiState.shoppingLists

    // The create button lives in the screen hosting the tabs; it asks this tab to open its sheet.
    LaunchedEffect(creating) {
        if (creating) {
            dialogState = ListDialogState.Create
            onCreatingHandled()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MenuButton(onMenuClick)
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
                    onPendingClick = { dialogState = ListDialogState.PendingItems(shoppingList.id) },
                    onEditClick = { dialogState = ListDialogState.Edit(shoppingList) },
                    onDeleteClick = { dialogState = ListDialogState.ConfirmDelete(shoppingList) },
                    shape = cardShape(index, lists.size),
                    showDivider = index > 0
                )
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

        is ListDialogState.PendingItems -> {
            // Looked up on every update so the sheet follows the list while open, and closes if it goes away.
            val entry = lists.firstOrNull { it.shoppingList.id == state.listId }
            if (entry == null) {
                LaunchedEffect(Unit) { dialogState = ListDialogState.None }
            } else {
                PendingItemsSheet(entry = entry, onDismiss = { dialogState = ListDialogState.None })
            }
        }
    }
}

/** Every item of [entry]'s list that is still to buy. */
@Composable
private fun PendingItemsSheet(entry: ShoppingListEntry, onDismiss: () -> Unit) {
    AppSheet(title = entry.shoppingList.name, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(Res.string.list_pending_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.pendingItems.isEmpty()) {
                Text(
                    text = stringResource(Res.string.no_pending_items),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                entry.pendingItems.forEach { PendingItemLine(it) }
            }
        }
    }
}
