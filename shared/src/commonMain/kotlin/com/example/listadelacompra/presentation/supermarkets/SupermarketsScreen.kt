package com.example.listadelacompra.presentation.supermarkets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.SegmentedTabs
import com.example.listadelacompra.presentation.supermarkets.components.SupermarketEditor
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Which dialog the supermarkets screen has open, if any. */
private sealed interface SupermarketDialogState {
    data object None : SupermarketDialogState
    data object Create : SupermarketDialogState
    data class ConfirmDelete(val supermarket: Supermarket) : SupermarketDialogState
}

private val ScreenPadding = 16.dp

/**
 * The supermarkets as cards to swipe through; under them, the items the picked one sells (or
 * doesn't), grouped by category, each with the button that adds it to the supermarket or takes it
 * out. The picked supermarket is renamed right there, in place of the header of its items.
 */
@Composable
fun SupermarketsTab(
    onMenuClick: () -> Unit,
    creating: Boolean,
    onCreatingHandled: () -> Unit,
    modifier: Modifier = Modifier,
    sectionTabs: @Composable () -> Unit = {},
    viewModel: SupermarketsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val supermarkets = uiState.supermarkets
    var dialogState by remember { mutableStateOf<SupermarketDialogState>(SupermarketDialogState.None) }
    // Picking another supermarket leaves the renaming of the previous one.
    var renaming by remember(uiState.selected?.id) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    // The create button lives in the screen hosting the tabs; it asks this tab to open its sheet.
    LaunchedEffect(creating) {
        if (creating) {
            dialogState = SupermarketDialogState.Create
            onCreatingHandled()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = ScreenPadding)
            ) {
                MenuButton(onMenuClick)
                Text(
                    text = stringResource(Res.string.supermarkets_title),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        item(key = "sections") {
            Box(modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 16.dp)) { sectionTabs() }
        }
        if (supermarkets.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(Res.string.no_supermarkets_yet),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 24.dp)
                )
            }
            return@LazyColumn
        }
        item(key = "carousel") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = ScreenPadding),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                items(supermarkets, key = { it.id }) { supermarket ->
                    SupermarketCard(supermarket, selected = supermarket.id == uiState.selected?.id) {
                        viewModel.select(supermarket.id)
                    }
                }
            }
        }
        val selected = uiState.selected ?: return@LazyColumn
        item(key = "store-header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 18.dp, bottom = 6.dp)
            ) {
                if (renaming) {
                    RenameField(
                        initialName = selected.name,
                        onConfirm = { name ->
                            viewModel.rename(selected.id, name)
                            renaming = false
                        },
                        onCancel = { renaming = false }
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel(stringResource(Res.string.supermarket_items_sold), modifier = Modifier.weight(1f))
                        StoreMenu(
                            onEditClick = { renaming = true },
                            onDeleteClick = { dialogState = SupermarketDialogState.ConfirmDelete(selected) }
                        )
                    }
                }
                SegmentedTabs(
                    labels = listOf(
                        stringResource(Res.string.label_with_count, stringResource(Res.string.filter_added_items), uiState.addedCount),
                        stringResource(Res.string.label_with_count, stringResource(Res.string.filter_not_added_items), uiState.notAddedCount)
                    ),
                    selectedIndex = if (uiState.showingAdded) 0 else 1,
                    onSelect = { viewModel.showAdded(it == 0) }
                )
                if (uiState.addedCount + uiState.notAddedCount > 0) {
                    SearchField(uiState.searchQuery, viewModel::onSearchQueryChange)
                }
            }
        }
        if (uiState.storeItems.isEmpty()) {
            item(key = "store-empty") {
                Text(
                    text = stringResource(
                        when {
                            uiState.addedCount + uiState.notAddedCount == 0 -> Res.string.supermarket_no_items_created
                            uiState.searchQuery.isNotBlank() -> Res.string.no_items_match_filters
                            uiState.showingAdded -> Res.string.supermarket_none_added
                            else -> Res.string.supermarket_all_added
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = ScreenPadding + 4.dp, vertical = 16.dp)
                )
            }
        }
        uiState.storeGroups.forEach { (categoryName, storeItems) ->
            item(key = "category-$categoryName") {
                SectionLabel(
                    text = categoryName ?: stringResource(Res.string.category_none),
                    trailing = pluralStringResource(Res.plurals.item_count, storeItems.size, storeItems.size),
                    modifier = Modifier.padding(start = ScreenPadding, end = ScreenPadding, top = 18.dp, bottom = 2.dp)
                )
            }
            items(storeItems, key = { it.item.id }) { storeItem ->
                StoreItemRow(storeItem, selected.name, added = uiState.showingAdded) { viewModel.toggleItem(storeItem.item.id) }
            }
        }
    }

    when (val state = dialogState) {
        is SupermarketDialogState.None -> Unit

        is SupermarketDialogState.Create -> SupermarketEditor(
            title = stringResource(Res.string.create_supermarket_title),
            confirmLabel = stringResource(Res.string.create),
            items = uiState.items,
            categories = uiState.categories,
            onConfirm = { name, itemIds ->
                viewModel.create(name, itemIds)
                dialogState = SupermarketDialogState.None
            },
            onDismiss = { dialogState = SupermarketDialogState.None }
        )

        is SupermarketDialogState.ConfirmDelete -> ConfirmSheet(
            title = stringResource(Res.string.delete_supermarket_title),
            message = stringResource(Res.string.delete_supermarket_message, state.supermarket.name),
            onConfirm = {
                viewModel.delete(state.supermarket.id)
                dialogState = SupermarketDialogState.None
            },
            onDismiss = { dialogState = SupermarketDialogState.None }
        )
    }
}

/** A supermarket in the carousel; the selected one is filled with the primary color. */
@Composable
private fun SupermarketCard(supermarket: Supermarket, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val count = supermarket.itemIds.size
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) colors.primary else colors.surfaceContainerLowest,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        modifier = Modifier
            .width(180.dp)
            .height(132.dp)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(16.dp)) {
            Text(
                text = pluralStringResource(Res.plurals.item_count, count, count).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) colors.onPrimary.copy(alpha = 0.7f) else colors.onSurfaceVariant
            )
            Text(
                text = supermarket.name,
                fontSize = 24.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * The name of the supermarket being renamed, focused and ready to type; [onConfirm] gets it trimmed,
 * and only when it isn't blank.
 */
@Composable
private fun RenameField(initialName: String, onConfirm: (String) -> Unit, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // The cursor starts at the end, ready to keep typing.
    var value by remember { mutableStateOf(TextFieldValue(initialName, TextRange(initialName.length))) }
    val focusRequester = remember { FocusRequester() }
    val canConfirm = value.text.isNotBlank()
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { value = it },
            label = { Text(stringResource(Res.string.supermarket_name_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (canConfirm) onConfirm(value.text.trim()) }),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
        )
        IconButton(onClick = onCancel) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.cancel), tint = colors.onSurfaceVariant)
        }
        IconButton(
            onClick = { onConfirm(value.text.trim()) },
            enabled = canConfirm,
            shape = RoundedCornerShape(14.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.Check, contentDescription = stringResource(Res.string.save))
        }
    }
}

/** An item and the button that adds it to the supermarket ([added] false) or takes it out. */
@Composable
private fun StoreItemRow(storeItem: StoreItem, supermarketName: String, added: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val name = storeItem.item.name
    Column(modifier = Modifier.padding(horizontal = ScreenPadding)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(start = 4.dp)
        ) {
            // The category is the header of the group, so the row only needs the name.
            Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(
                onClick = onToggle,
                shape = RoundedCornerShape(14.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (added) colors.primaryContainer else colors.surfaceContainer,
                    contentColor = if (added) colors.onPrimaryContainer else colors.onSurface
                ),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    if (added) Icons.Filled.Check else Icons.Filled.Add,
                    contentDescription = stringResource(
                        if (added) Res.string.remove_from_store else Res.string.add_to_store,
                        name,
                        supermarketName
                    ),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(color = colors.surfaceContainer)
    }
}

/** ⋮ with the actions on the selected supermarket: rename it or delete it. */
@Composable
private fun StoreMenu(onEditClick: () -> Unit, onDeleteClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.more_options), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.modify)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEditClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.eliminate)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = {
                    expanded = false
                    onDeleteClick()
                }
            )
        }
    }
}
