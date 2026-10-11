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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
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
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.FiltersButton
import com.example.listadelacompra.presentation.common.GroupHeader
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SortToggleButton
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.detail.components.ItemSheet
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.presentation.detail.components.ShoppingItemRow
import com.example.listadelacompra.presentation.supermarkets.components.SupermarketEditor
import com.example.listadelacompra.ui.theme.DisplayFontFamily
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private sealed interface ItemDialogState {
    data object None : ItemDialogState
    data object Create : ItemDialogState
    data object CreateCategory : ItemDialogState
    data object CreateSupermarket : ItemDialogState
    data class Edit(val item: ShoppingItem) : ItemDialogState
    data class ConfirmRemove(val item: ShoppingItem) : ItemDialogState
}

private val ScreenPadding = 20.dp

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

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = { CreateMenuButton { dialogState = it } }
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
                onToggleAllChecked = viewModel::toggleAllChecked,
                onClearCategories = viewModel::clearCategoryFilter,
                onToggleSupermarket = viewModel::toggleSupermarketFilter,
                onClearSupermarkets = viewModel::clearSupermarketFilter,
                onToggleFilters = viewModel::toggleFiltersVisible,
                onToggleAllCategories = viewModel::toggleAllCategoriesExpanded
            )
            LazyColumn(
                contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 4.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Tells that the progress above counts the whole list, not only what is shown.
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
                    itemsIndexed(uiState.items, key = { _, item -> item.id }) { index, item ->
                        // Without group headers, each row names its category.
                        val categoryName = item.categoryId?.let(categoryNames::get)
                            ?: stringResource(Res.string.category_none)
                        ItemRow(item, index, uiState.items.size, viewModel::toggleChecked, categoryName, uiState.supermarketNames[item.id], onItemClick) {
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
                                modifier = Modifier.animateItem()
                            )
                        }
                        if (expanded) {
                            itemsIndexed(group.items, key = { _, item -> item.id }) { index, item ->
                                ItemRow(
                                    item, index, group.items.size, viewModel::toggleChecked, null, uiState.supermarketNames[item.id],
                                    onItemClick, Modifier.animateItem()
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
            onDismiss = { dialogState = ItemDialogState.None }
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
    }
}

/**
 * The create button of the list: everything but another list can be created from here, so it opens
 * a menu to add an item to this list or create a category or a supermarket.
 */
@Composable
private fun CreateMenuButton(onPick: (ItemDialogState) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    // The menu anchors to this box, so it opens over the button.
    Box {
        ExtendedFloatingActionButton(
            onClick = { expanded = true },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(Res.string.create)) },
            containerColor = colors.inverseSurface,
            contentColor = colors.inverseOnSurface
        )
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
    onToggleAllChecked: () -> Unit,
    onClearCategories: () -> Unit,
    onToggleSupermarket: (SupermarketFilter) -> Unit,
    onClearSupermarkets: () -> Unit,
    onToggleFilters: () -> Unit,
    onToggleAllCategories: () -> Unit
) {
    // Padding goes on each child so the chip rows can scroll up to the screen edges.
    Column(
        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackButton(onBackClick)
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                if (uiState.totalCount > 0) {
                    FiltersButton(uiState.filtersVisible, uiState.activeFilterCount, onToggleFilters)
                }
                SortToggleButton(uiState.sortOrder, onToggleSort)
                IconButton(onClick = onToggleView, colors = headerButtonColors()) {
                    Icon(
                        if (uiState.viewMode == ViewMode.FLAT) Icons.Filled.ViewAgenda else Icons.Filled.ViewList,
                        contentDescription = stringResource(
                            if (uiState.viewMode == ViewMode.FLAT) Res.string.view_by_category else Res.string.view_flat
                        )
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = listName,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (uiState.totalCount > 0) {
                CheckAllCard(uiState.checkedCount, uiState.totalCount, onToggleAllChecked)
            }
        }

        SearchField(
            uiState.searchQuery,
            onSearchQueryChange,
            modifier = Modifier.padding(horizontal = ScreenPadding),
            placeholder = stringResource(Res.string.search_items_or_categories_hint)
        )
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
            visible = uiState.totalCount > 0 && uiState.filtersVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CheckedFilterRow(uiState, onCheckedFilterChange)
                // Filtering by category only makes sense when the items span more than one.
                val categoryOptions = uiState.filterCategories.size + if (uiState.hasUncategorized) 1 else 0
                if (categoryOptions > 1) {
                    CategoryFilterRow(uiState, onToggleCategory, onClearCategories)
                }
                // Likewise, only when the items are spread over more than one supermarket option.
                val supermarketOptions = uiState.filterSupermarkets.size + if (uiState.hasWithoutSupermarket) 1 else 0
                if (supermarketOptions > 1) {
                    SupermarketFilterRow(uiState, onToggleSupermarket, onClearSupermarkets)
                }
            }
        }
    }
}

/**
 * Progress of the whole list with the check that marks every item as bought, or none if all were.
 * The whole card toggles; its check lines up with the checks of the item rows below.
 */
@Composable
private fun CheckAllCard(checkedCount: Int, totalCount: Int, onToggleAll: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val allChecked = checkedCount == totalCount
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = allChecked, role = Role.Checkbox, onValueChange = { onToggleAll() })
                .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoundCheck(checked = allChecked, onCheckedChange = null)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (allChecked) Res.string.uncheck_all_items_action else Res.string.check_all_items_action
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(Res.string.list_progress_bought, checkedCount, totalCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { checkedCount.toFloat() / totalCount },
                    color = colors.primary,
                    trackColor = colors.outlineVariant,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
            }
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
    index: Int,
    count: Int,
    onCheckedChange: (itemId: Long, isChecked: Boolean) -> Unit,
    categoryName: String?,
    supermarketNames: List<String>?,
    onItemClick: (itemId: Long) -> Unit,
    modifier: Modifier = Modifier,
    setDialog: (ItemDialogState) -> Unit
) {
    ShoppingItemRow(
        item = item,
        onCheckedChange = { checked -> onCheckedChange(item.id, checked) },
        onClick = { onItemClick(item.id) },
        onEditClick = { setDialog(ItemDialogState.Edit(item)) },
        onRemoveClick = { setDialog(ItemDialogState.ConfirmRemove(item)) },
        shape = cardShape(index, count),
        showDivider = index > 0,
        modifier = modifier,
        categoryName = categoryName,
        supermarketNames = supermarketNames.orEmpty()
    )
}
