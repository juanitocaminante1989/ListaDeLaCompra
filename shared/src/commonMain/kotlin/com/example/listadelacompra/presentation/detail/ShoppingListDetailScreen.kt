package com.example.listadelacompra.presentation.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.presentation.common.CategoryFilter
import com.example.listadelacompra.presentation.common.SupermarketFilter
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.price.ListTotal
import com.example.listadelacompra.domain.price.SupermarketItemPrice
import com.example.listadelacompra.presentation.itemdetail.formatEuros
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.FiltersButton
import com.example.listadelacompra.presentation.common.GroupHeader
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.SortOrder
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.ShareFormat
import com.example.listadelacompra.presentation.common.ShareFormatSheet
import com.example.listadelacompra.presentation.common.rememberTextSharer
import com.example.listadelacompra.presentation.common.appLinkShareText
import com.example.listadelacompra.presentation.common.shoppingListShareText
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.detail.components.ShoppingItemRow
import com.example.listadelacompra.presentation.supermarkets.components.SupermarketEditor
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Which dialog or sheet the list detail has open, if any. */
private sealed interface ItemDialogState {
    data object None : ItemDialogState
    data object Create : ItemDialogState
    data object CreateCategory : ItemDialogState
    data object CreateSupermarket : ItemDialogState
    data class Edit(val item: ShoppingItem) : ItemDialogState
    data class ConfirmRemove(val item: ShoppingItem) : ItemDialogState
    data object ChooseShareFormat : ItemDialogState
}

private val ScreenPadding = 20.dp

/**
 * The items of the list [listId]: search, sort, filters, flat or by-category view, and adding,
 * editing, buying and removing items.
 */
@Composable
fun ShoppingListDetailScreen(
    listId: Long,
    listName: String,
    onBackClick: () -> Unit,
    onItemClick: (itemId: Long) -> Unit,
    viewModel: ShoppingListDetailViewModel = koinViewModel(parameters = { parametersOf(listId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<ItemDialogState>(ItemDialogState.None) }
    val colors = MaterialTheme.colorScheme
    val categoryNames = remember(uiState.categories) { uiState.categories.associate { it.id to it.name } }
    val shareText = rememberTextSharer()
    // Shared once the sheet to choose the format is gone.
    var pendingShare by remember { mutableStateOf<ShareFormat?>(null) }

    // Only what is still to buy is shared, whatever the search and filters show.
    LaunchedEffect(pendingShare) {
        when (pendingShare) {
            ShareFormat.TEXT -> shareText(
                shoppingListShareText(listName, uiState.pendingItems) { unit, quantity ->
                    getPluralString(unit.quantityPluralsRes(), quantity, quantity)
                }
            )
            ShareFormat.APP_LINK -> shareText(appLinkShareText(listName, viewModel.pendingShareLink(listName)))
            null -> return@LaunchedEffect
        }
        pendingShare = null
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (uiState.totalCount > 0) {
                ShoppingBar(uiState, onAddPick = { dialogState = it }, onToggleAllChecked = viewModel::toggleAllChecked)
            }
        },
        floatingActionButton = {
            // An empty list has no progress bar to hold the add button.
            if (uiState.totalCount == 0) {
                AddMenuButton(large = true) { dialogState = it }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DetailHeader(
                listName = listName,
                uiState = uiState,
                onBackClick = onBackClick,
                onToggleSort = viewModel::toggleSortOrder,
                onToggleView = viewModel::toggleViewMode,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onCheckedFilterChange = viewModel::onCheckedFilterChange,
                onToggleCategory = viewModel::toggleCategoryFilter,
                onClearCategories = viewModel::clearCategoryFilter,
                onToggleSupermarket = viewModel::toggleSupermarketFilter,
                onClearSupermarkets = viewModel::clearSupermarketFilter,
                onToggleFilters = viewModel::toggleFiltersVisible,
                onToggleAllCategories = viewModel::toggleAllCategoriesExpanded,
                onShare = { dialogState = ItemDialogState.ChooseShareFormat }
            )
            LazyColumn(
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Tells that the progress below counts the whole list, not only what is shown.
                if (uiState.hasActiveFilters && uiState.items.isNotEmpty() && uiState.items.size < uiState.totalCount) {
                    item(key = "filter-summary") {
                        FilterSummary(uiState.items.size, uiState.totalCount, viewModel::clearFilters)
                    }
                }
                if (uiState.items.isEmpty() && uiState.searchQuery.isNotBlank()) {
                    item(key = "no-results") { NoSearchResults(uiState.searchQuery) }
                } else if (uiState.items.isEmpty() && uiState.totalCount > 0) {
                    item(key = "no-filtered") { NoFilteredItems(uiState, viewModel::clearFilters) }
                }
                if (uiState.viewMode == ViewMode.FLAT) {
                    // What is still to buy comes first; what is already in the cart goes below it.
                    val (inCart, toBuy) = uiState.items.partition { it.isChecked }
                    items(toBuy, key = { it.id }) { item ->
                        // Without group headers, each row names its category.
                        val categoryName = item.categoryId?.let(categoryNames::get)
                            ?: stringResource(Res.string.category_none)
                        ItemRow(
                            item, viewModel::toggleChecked, categoryName, uiState.supermarketNames[item.id], onItemClick,
                            Modifier.animateItem(), notified = uiState.notifiedOf(item.id), onNotifiedChange = viewModel::setNotified,
                            prices = uiState.prices[item.id].orEmpty()
                        ) {
                            dialogState = it
                        }
                    }
                    if (inCart.isNotEmpty()) {
                        item(key = "in-cart") {
                            SectionLabel(
                                stringResource(Res.string.in_cart_title, inCart.size),
                                modifier = Modifier.padding(top = if (toBuy.isEmpty()) 0.dp else 12.dp).animateItem()
                            )
                        }
                    }
                    items(inCart, key = { it.id }) { item ->
                        val categoryName = item.categoryId?.let(categoryNames::get)
                            ?: stringResource(Res.string.category_none)
                        ItemRow(
                            item, viewModel::toggleChecked, categoryName, uiState.supermarketNames[item.id], onItemClick,
                            Modifier.animateItem(), notified = uiState.notifiedOf(item.id), onNotifiedChange = viewModel::setNotified,
                            prices = uiState.prices[item.id].orEmpty()
                        ) {
                            dialogState = it
                        }
                    }
                } else {
                    uiState.groups.forEachIndexed { groupIndex, group ->
                        val categoryId = group.category?.id
                        val expanded = categoryId in uiState.expandedCategoryIds
                        item(key = "header-$categoryId") {
                            GroupHeader(
                                title = group.category?.name ?: stringResource(Res.string.category_none),
                                progress = stringResource(Res.string.list_progress, group.checkedCount, group.totalCount),
                                isFirst = groupIndex == 0,
                                expanded = expanded,
                                onToggle = { viewModel.toggleCategoryExpanded(categoryId) },
                                modifier = Modifier.animateItem(),
                                // The list already leaves a gap between its items; a little more sets
                                // a group apart from the open one above it.
                                spacingAbove = if (uiState.groups.getOrNull(groupIndex - 1)?.category?.id in uiState.expandedCategoryIds) 10.dp else 0.dp
                            )
                        }
                        if (expanded) {
                            items(group.items, key = { it.id }) { item ->
                                ItemRow(
                                    item, viewModel::toggleChecked, null, uiState.supermarketNames[item.id],
                                    onItemClick, Modifier.animateItem(),
                                    notified = uiState.notifiedOf(item.id), onNotifiedChange = viewModel::setNotified,
                                    prices = uiState.prices[item.id].orEmpty()
                                ) {
                                    dialogState = it
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    when (val state = dialogState) {
        is ItemDialogState.None -> Unit

        is ItemDialogState.Create -> ItemSheet(
            title = stringResource(Res.string.add_item_title),
            categories = uiState.categories,
            suggestions = uiState.suggestions,
            onConfirm = { input ->
                viewModel.addItem(input)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None },
            keepExistingItemDetails = true,
            supermarkets = uiState.supermarkets
        )

        is ItemDialogState.CreateCategory -> TextFieldSheet(
            title = stringResource(Res.string.create_category_title),
            label = stringResource(Res.string.category_name_hint),
            confirmLabel = stringResource(Res.string.create),
            onConfirm = { name ->
                viewModel.addCategory(name)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.CreateSupermarket -> SupermarketEditor(
            title = stringResource(Res.string.create_supermarket_title),
            confirmLabel = stringResource(Res.string.create),
            items = uiState.catalogItems,
            categories = uiState.categories,
            onConfirm = { name, itemIds ->
                viewModel.addSupermarket(name, itemIds)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.Edit -> ItemSheet(
            title = stringResource(Res.string.edit_item_title),
            initialName = state.item.name,
            initialQuantity = state.item.quantity.toString(),
            initialUnit = state.item.unit,
            categories = uiState.categories,
            initialCategoryId = state.item.categoryId,
            onConfirm = { input ->
                viewModel.updateItem(state.item.id, input)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.ConfirmRemove -> ConfirmSheet(
            title = stringResource(Res.string.remove_item_title),
            message = stringResource(Res.string.remove_item_message, state.item.name),
            confirmLabel = stringResource(Res.string.remove),
            onConfirm = {
                viewModel.removeItem(state.item.id)
                dialogState = ItemDialogState.None
            },
            onDismiss = { dialogState = ItemDialogState.None }
        )

        is ItemDialogState.ChooseShareFormat -> ShareFormatSheet(
            title = stringResource(Res.string.share_list),
            onSelect = { pendingShare = it },
            onDismiss = { dialogState = ItemDialogState.None }
        )
    }
}

/**
 * The add button of the list: everything but another list can be created from here, so it opens
 * a menu to add an item to this list or create a category or a supermarket. [large] is the
 * floating button of an empty list; otherwise it is the square button of the shopping bar.
 */
@Composable
private fun AddMenuButton(large: Boolean, onPick: (ItemDialogState) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    // The menu anchors to this box, so it opens over the button.
    Box {
        if (large) {
            ExtendedFloatingActionButton(
                onClick = { expanded = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(Res.string.create)) },
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            )
        } else {
            IconButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(16.dp),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurface
                ),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.create))
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf(
                Triple(Res.string.add_item_title, Icons.Outlined.ShoppingBasket, ItemDialogState.Create),
                Triple(Res.string.create_category_title, Icons.Outlined.Sell, ItemDialogState.CreateCategory),
                Triple(Res.string.create_supermarket_title, Icons.Outlined.Storefront, ItemDialogState.CreateSupermarket)
            ).forEach { (label, icon, state) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { Icon(icon, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onPick(state)
                    }
                )
            }
        }
    }
}

/**
 * What is still to buy is reckoned to cost, and how many pending items have no price and are left
 * out; nothing while no pending item has a price.
 */
@Composable
private fun PendingTotal(total: ListTotal, modifier: Modifier = Modifier) {
    if (total.pricedCount == 0) return
    val separator = stringResource(Res.string.decimal_separator).first()
    val amount = stringResource(Res.string.price_euros, formatEuros(total.total, separator))
    val text = if (total.unpricedCount > 0) {
        stringResource(Res.string.list_pending_total_unpriced, amount, total.unpricedCount)
    } else {
        stringResource(Res.string.list_pending_total, amount)
    }
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Floating bar at the bottom while shopping: the progress of the whole list, the add button and
 * the shortcut that marks every item as bought, or none if all were.
 */
@Composable
private fun ShoppingBar(
    uiState: ShoppingListDetailUiState,
    onAddPick: (ItemDialogState) -> Unit,
    onToggleAllChecked: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val allChecked = uiState.checkedCount == uiState.totalCount
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        shadowElevation = 12.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.list_progress, uiState.checkedCount, uiState.totalCount),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    PendingTotal(uiState.pendingTotal, modifier = Modifier.weight(1f, fill = false))
                }
                LinearProgressIndicator(
                    progress = { uiState.checkedCount.toFloat() / uiState.totalCount },
                    color = colors.primary,
                    trackColor = colors.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }
            AddMenuButton(large = false, onPick = onAddPick)
            Button(
                onClick = onToggleAllChecked,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    stringResource(if (allChecked) Res.string.uncheck_all_short else Res.string.check_all_short),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun DetailHeader(
    listName: String,
    uiState: ShoppingListDetailUiState,
    onBackClick: () -> Unit,
    onToggleSort: () -> Unit,
    onToggleView: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCheckedFilterChange: (CheckedFilter) -> Unit,
    onToggleCategory: (CategoryFilter) -> Unit,
    onClearCategories: () -> Unit,
    onToggleSupermarket: (SupermarketFilter) -> Unit,
    onClearSupermarkets: () -> Unit,
    onToggleFilters: () -> Unit,
    onToggleAllCategories: () -> Unit,
    onShare: () -> Unit
) {
    // Filtering by category or supermarket only makes sense when the items span more than one;
    // without either, there is nothing behind the filters button.
    val categoryOptions = uiState.filterCategories.size + if (uiState.hasUncategorized) 1 else 0
    val supermarketOptions = uiState.filterSupermarkets.size + if (uiState.hasWithoutSupermarket) 1 else 0
    val hasMoreFilters = categoryOptions > 1 || supermarketOptions > 1
    // Padding goes on each child so the chip rows can scroll up to the screen edges.
    Column(
        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BackButton(onBackClick)
            Text(
                text = listName,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (hasMoreFilters) {
                FiltersButton(uiState.filtersVisible, uiState.activeFilterCount, onToggleFilters)
            }
            ViewOptionsMenu(uiState, onToggleSort, onToggleView, onShare)
        }

        if (uiState.totalCount > 0) {
            SearchField(
                uiState.searchQuery,
                onSearchQueryChange,
                modifier = Modifier.padding(horizontal = ScreenPadding),
                placeholder = stringResource(Res.string.search_items_hint_detail)
            )
        }
        // Bought or not is the filter used while shopping, so it is always at hand.
        if (uiState.totalCount > 0) {
            CheckedFilterRow(uiState, onCheckedFilterChange)
        }
        if (uiState.viewMode == ViewMode.BY_CATEGORY && uiState.groups.isNotEmpty()) {
            TextButton(
                onClick = onToggleAllCategories,
                // The button's own padding lines its icon up with the search field's edge.
                modifier = Modifier.padding(start = ScreenPadding - 12.dp)
            ) {
                Icon(
                    if (uiState.allGroupsExpanded) Icons.Filled.UnfoldLess else Icons.Filled.UnfoldMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    stringResource(if (uiState.allGroupsExpanded) Res.string.collapse_all_categories else Res.string.expand_all_categories),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        AnimatedVisibility(
            visible = hasMoreFilters && uiState.filtersVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (categoryOptions > 1) {
                    CategoryFilterRow(uiState, onToggleCategory, onClearCategories)
                }
                if (supermarketOptions > 1) {
                    SupermarketFilterRow(uiState, onToggleSupermarket, onClearSupermarkets)
                }
            }
        }
    }
}

/** The ⋮ of the header: how the list is grouped and in which order, and sharing what is left to buy. */
@Composable
private fun ViewOptionsMenu(uiState: ShoppingListDetailUiState, onToggleSort: () -> Unit, onToggleView: () -> Unit, onShare: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, colors = headerButtonColors(), shape = HeaderButtonShape) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val flat = uiState.viewMode == ViewMode.FLAT
            DropdownMenuItem(
                text = { Text(stringResource(if (flat) Res.string.view_by_category else Res.string.view_flat)) },
                leadingIcon = { Icon(if (flat) Icons.Filled.ViewAgenda else Icons.Filled.ViewList, contentDescription = null) },
                onClick = {
                    expanded = false
                    onToggleView()
                }
            )
            val ascending = uiState.sortOrder == SortOrder.ASCENDING
            DropdownMenuItem(
                text = { Text(stringResource(if (ascending) Res.string.sort_descending else Res.string.sort_ascending)) },
                leadingIcon = { Icon(Icons.Filled.SortByAlpha, contentDescription = null) },
                onClick = {
                    expanded = false
                    onToggleSort()
                }
            )
            // With nothing left to buy there is nothing to share.
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.share_list)) },
                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                enabled = uiState.pendingItems.isNotEmpty(),
                onClick = {
                    expanded = false
                    onShare()
                }
            )
        }
    }
}

/** Single-choice chips with how many items each option has in the whole list. */
@Composable
private fun CheckedFilterRow(uiState: ShoppingListDetailUiState, onChange: (CheckedFilter) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding)
    ) {
        CheckedFilter.entries.forEach { filter ->
            val count = when (filter) {
                CheckedFilter.ALL -> uiState.totalCount
                CheckedFilter.PENDING -> uiState.totalCount - uiState.checkedCount
                CheckedFilter.CHECKED -> uiState.checkedCount
            }
            FilterOptionChip(stringResource(filter.labelRes()), uiState.checkedFilter == filter, count = count) {
                onChange(filter)
            }
        }
    }
}

private fun CheckedFilter.labelRes() = when (this) {
    CheckedFilter.ALL -> Res.string.filter_all_items
    CheckedFilter.PENDING -> Res.string.filter_pending_items
    CheckedFilter.CHECKED -> Res.string.filter_checked_items
}

/** Multi-choice chips, scrolling sideways when there are many categories; selected ones show a check. */
@Composable
private fun CategoryFilterRow(
    uiState: ShoppingListDetailUiState,
    onToggle: (CategoryFilter) -> Unit,
    onClear: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding)
    ) {
        FilterOptionChip(
            stringResource(Res.string.filter_all_categories),
            uiState.categoryFilter.isEmpty(),
            onClick = onClear
        )
        uiState.filterCategories.forEach { category ->
            val filter = CategoryFilter.Of(category.id)
            FilterOptionChip(category.name, filter in uiState.categoryFilter, showCheck = true) { onToggle(filter) }
        }
        if (uiState.hasUncategorized) {
            FilterOptionChip(
                stringResource(Res.string.category_none),
                CategoryFilter.Uncategorized in uiState.categoryFilter,
                showCheck = true
            ) { onToggle(CategoryFilter.Uncategorized) }
        }
    }
}

/** Multi-choice chips like the category ones, to see what can be bought in the chosen supermarkets. */
@Composable
private fun SupermarketFilterRow(
    uiState: ShoppingListDetailUiState,
    onToggle: (SupermarketFilter) -> Unit,
    onClear: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ScreenPadding)
    ) {
        FilterOptionChip(
            stringResource(Res.string.filter_all_supermarkets),
            uiState.supermarketFilter.isEmpty(),
            onClick = onClear
        )
        uiState.filterSupermarkets.forEach { supermarket ->
            val filter = SupermarketFilter.Of(supermarket.id)
            FilterOptionChip(supermarket.name, filter in uiState.supermarketFilter, showCheck = true) { onToggle(filter) }
        }
        if (uiState.hasWithoutSupermarket) {
            FilterOptionChip(
                stringResource(Res.string.supermarket_none),
                SupermarketFilter.NoSupermarket in uiState.supermarketFilter,
                showCheck = true
            ) { onToggle(SupermarketFilter.NoSupermarket) }
        }
    }
}

/** "Showing X of Y" above the items while the search or a filter hides some of them. */
@Composable
private fun FilterSummary(shownCount: Int, totalCount: Int, onClearFilters: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.showing_filtered_items, shownCount, totalCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onClearFilters) {
            Text(stringResource(Res.string.clear_filters))
        }
    }
}

@Composable
private fun NoFilteredItems(uiState: ShoppingListDetailUiState, onClearFilters: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 8.dp)
    ) {
        Text(
            text = stringResource(
                when {
                    uiState.categoryFilter.isNotEmpty() -> Res.string.no_filtered_items
                    uiState.supermarketFilter.isNotEmpty() -> Res.string.no_supermarket_filtered_items
                    uiState.checkedFilter == CheckedFilter.CHECKED -> Res.string.no_checked_items
                    else -> Res.string.no_pending_items
                }
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        FilledTonalButton(
            onClick = onClearFilters,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = colors.surfaceContainer,
                contentColor = colors.onSurface
            )
        ) {
            Text(stringResource(Res.string.clear_filters))
        }
    }
}

@Composable
private fun ItemRow(
    item: ShoppingItem,
    onCheckedChange: (itemId: Long, isChecked: Boolean) -> Unit,
    categoryName: String?,
    supermarketNames: List<String>?,
    onItemClick: (itemId: Long) -> Unit,
    modifier: Modifier = Modifier,
    notified: Boolean? = null,
    onNotifiedChange: (itemId: Long, notified: Boolean) -> Unit = { _, _ -> },
    prices: List<SupermarketItemPrice> = emptyList(),
    setDialog: (ItemDialogState) -> Unit
) {
    ShoppingItemRow(
        item = item,
        onCheckedChange = { checked -> onCheckedChange(item.id, checked) },
        onClick = { onItemClick(item.id) },
        onEditClick = { setDialog(ItemDialogState.Edit(item)) },
        onRemoveClick = { setDialog(ItemDialogState.ConfirmRemove(item)) },
        shape = CardShape,
        showDivider = false,
        modifier = modifier,
        categoryName = categoryName,
        supermarketNames = supermarketNames.orEmpty(),
        prices = prices,
        notified = notified,
        onNotifiedChange = { onNotifiedChange(item.id, it) }
    )
}
