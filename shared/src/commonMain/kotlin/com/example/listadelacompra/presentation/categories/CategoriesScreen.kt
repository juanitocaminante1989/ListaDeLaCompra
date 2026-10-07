package com.example.listadelacompra.presentation.categories

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.presentation.categories.components.CategoryRow
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.FiltersButton
import com.example.listadelacompra.presentation.common.NoFilteredResults
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.SortToggleButton
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.TextFieldSheet
import com.example.listadelacompra.presentation.common.cardShape
import org.koin.compose.viewmodel.koinViewModel

private sealed interface CategoryDialogState {
    data object None : CategoryDialogState
    data object Create : CategoryDialogState
    data class Edit(val category: Category) : CategoryDialogState
    data class ConfirmDelete(val category: Category) : CategoryDialogState
}

@Composable
fun CategoriesTab(
    onMenuClick: () -> Unit,
    creating: Boolean,
    onCreatingHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoriesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val categories = uiState.entries
    var dialogState by remember { mutableStateOf<CategoryDialogState>(CategoryDialogState.None) }
    val colors = MaterialTheme.colorScheme

    // The create button lives in the screen hosting the tabs; it asks this tab to open its sheet.
    LaunchedEffect(creating) {
        if (creating) {
            dialogState = CategoryDialogState.Create
            onCreatingHandled()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        CategoriesHeader(
            uiState = uiState,
            onMenuClick = onMenuClick,
            onToggleSort = viewModel::toggleSortOrder,
            onToggleFilters = viewModel::toggleFiltersVisible,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onUsageFilterChange = viewModel::onUsageFilterChange
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (categories.isEmpty() && uiState.searchQuery.isNotBlank()) {
                item(key = "no-results") { NoSearchResults(uiState.searchQuery) }
            } else if (categories.isEmpty() && uiState.hasActiveFilters) {
                item(key = "no-filtered") {
                    NoFilteredResults(stringResource(Res.string.no_categories_match_filters), viewModel::clearFilters)
                }
            }
            itemsIndexed(categories, key = { _, entry -> entry.category.id }) { index, entry ->
                CategoryRow(
                    entry = entry,
                    onEditClick = { dialogState = CategoryDialogState.Edit(entry.category) },
                    onDeleteClick = { dialogState = CategoryDialogState.ConfirmDelete(entry.category) },
                    shape = cardShape(index, categories.size),
                    showDivider = index > 0
                )
            }
            if (categories.isNotEmpty()) {
                item(key = "delete-hint") {
                    Text(
                        text = stringResource(Res.string.delete_category_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp)
                    )
                }
            }
        }
    }

    when (val state = dialogState) {
        is CategoryDialogState.None -> Unit

        is CategoryDialogState.Create -> TextFieldSheet(
            title = stringResource(Res.string.create_category_title),
            label = stringResource(Res.string.category_name_hint),
            confirmLabel = stringResource(Res.string.create),
            onConfirm = { name ->
                viewModel.create(name)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )

        is CategoryDialogState.Edit -> TextFieldSheet(
            title = stringResource(Res.string.edit_category_title),
            label = stringResource(Res.string.category_name_hint),
            confirmLabel = stringResource(Res.string.accept),
            initialValue = state.category.name,
            onConfirm = { name ->
                viewModel.rename(state.category.id, name)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )

        is CategoryDialogState.ConfirmDelete -> ConfirmSheet(
            title = stringResource(Res.string.delete_category_title),
            message = stringResource(Res.string.delete_category_message, state.category.name),
            onConfirm = {
                viewModel.delete(state.category.id)
                dialogState = CategoryDialogState.None
            },
            onDismiss = { dialogState = CategoryDialogState.None }
        )
    }
}

private val ScreenPadding = 20.dp

/** Same header as the other collection screens: actions, title, search and the filters that fold away. */
@Composable
private fun CategoriesHeader(
    uiState: CategoriesUiState,
    onMenuClick: () -> Unit,
    onToggleSort: () -> Unit,
    onToggleFilters: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onUsageFilterChange: (CategoryUsageFilter) -> Unit
) {
    // Padding goes on each child so the chip row can scroll up to the screen edges.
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
            MenuButton(onMenuClick)
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                if (uiState.totalCount > 0) {
                    val activeCount = if (uiState.usageFilter != CategoryUsageFilter.ALL) 1 else 0
                    FiltersButton(uiState.filtersVisible, activeCount, onToggleFilters)
                }
                SortToggleButton(uiState.sortOrder, onToggleSort)
            }
        }
        Column(modifier = Modifier.padding(horizontal = ScreenPadding)) {
            ScreenTitle(
                title = stringResource(Res.string.categories_title),
                subtitle = pluralStringResource(Res.plurals.category_count, uiState.totalCount, uiState.totalCount)
            )
        }
        if (uiState.totalCount > 0) {
            SearchField(
                uiState.searchQuery,
                onSearchQueryChange,
                modifier = Modifier.padding(horizontal = ScreenPadding),
                placeholder = stringResource(Res.string.search_categories_hint)
            )
        }
        AnimatedVisibility(
            visible = uiState.totalCount > 0 && uiState.filtersVisible,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            FilterChipRow(ScreenPadding) {
                CategoryUsageFilter.entries.forEach { filter ->
                    val count = when (filter) {
                        CategoryUsageFilter.ALL -> uiState.totalCount
                        CategoryUsageFilter.WITH_ITEMS -> uiState.withItemsCount
                        CategoryUsageFilter.EMPTY -> uiState.totalCount - uiState.withItemsCount
                    }
                    FilterOptionChip(stringResource(filter.labelRes()), uiState.usageFilter == filter, count = count) {
                        onUsageFilterChange(filter)
                    }
                }
            }
        }
    }
}

private fun CategoryUsageFilter.labelRes() = when (this) {
    CategoryUsageFilter.ALL -> Res.string.filter_all_categories
    CategoryUsageFilter.WITH_ITEMS -> Res.string.filter_categories_with_items
    CategoryUsageFilter.EMPTY -> Res.string.filter_empty_categories
}
