package com.example.listadelacompra.presentation.lists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SortMenuButton
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.lists.components.PendingItemLine
import com.example.listadelacompra.presentation.lists.components.CompletedListRow
import com.example.listadelacompra.presentation.lists.components.FeaturedListTile
import com.example.listadelacompra.presentation.lists.components.ListActions
import com.example.listadelacompra.presentation.lists.components.ListTile
import org.koin.compose.viewmodel.koinViewModel

/** Which dialog or sheet the lists tab has open, if any. */
private sealed interface ListDialogState {
    data object None : ListDialogState
    data object Create : ListDialogState
    data class Edit(val shoppingList: ShoppingList) : ListDialogState
    data class ConfirmDelete(val shoppingList: ShoppingList) : ListDialogState
    data class PendingItems(val listId: Long) : ListDialogState
}

/**
 * The lists tab: a summary of what is left to buy, the featured list and the others, and
 * creating, renaming, pinning and deleting.
 */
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

    val actionsFor = { entry: ShoppingListEntry ->
        val shoppingList = entry.shoppingList
        ListActions(
            onClick = { onListClick(shoppingList.id, shoppingList.name) },
            onPendingClick = { dialogState = ListDialogState.PendingItems(shoppingList.id) },
            onPinClick = { viewModel.togglePinned(shoppingList.id) },
            onEditClick = { dialogState = ListDialogState.Edit(shoppingList) },
            onDeleteClick = { dialogState = ListDialogState.ConfirmDelete(shoppingList) }
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MenuButton(onMenuClick)
                    Spacer(modifier = Modifier.weight(1f))
                    if (lists.size > 1) SortMenuButton(uiState.sort, viewModel::onSortChange)
                }
                PendingHeadline(uiState)
            }
        }
        uiState.featured?.let { featured ->
            item(key = featured.shoppingList.id, span = { GridItemSpan(maxLineSpan) }) {
                FeaturedListTile(featured, actionsFor(featured))
            }
        }
        // Lists still to buy go in two columns; finished ones in slim full-width rows after them.
        items(uiState.inProgress, key = { it.shoppingList.id }) { entry ->
            ListTile(entry, actionsFor(entry))
        }
        items(uiState.completed, key = { it.shoppingList.id }, span = { GridItemSpan(maxLineSpan) }) { entry ->
            CompletedListRow(entry, actionsFor(entry))
        }
        if (lists.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(Res.string.no_lists_yet),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 4.dp)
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

/** "You still have N things to buy in M lists", with the count in the primary color. */
@Composable
private fun PendingHeadline(uiState: ShoppingListsUiState) {
    val colors = MaterialTheme.colorScheme
    if (uiState.pendingTotal == 0) {
        ScreenTitle(
            title = stringResource(Res.string.shopping_lists_title),
            subtitle = if (uiState.shoppingLists.isEmpty()) {
                null
            } else {
                stringResource(Res.string.no_pending_items)
            }
        )
        return
    }
    val things = pluralStringResource(Res.plurals.home_pending_things, uiState.pendingTotal, uiState.pendingTotal)
    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(
            text = stringResource(Res.string.home_pending_intro),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
        Text(
            text = buildAnnotatedString {
                val count = uiState.pendingTotal.toString()
                val at = things.indexOf(count)
                append(things)
                if (at >= 0) addStyle(SpanStyle(color = colors.primary), at, at + count.length)
            },
            fontSize = 52.sp,
            lineHeight = 56.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-2).sp
        )
        Text(
            text = pluralStringResource(Res.plurals.home_pending_lists, uiState.listsWithPending, uiState.listsWithPending),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant
        )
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
