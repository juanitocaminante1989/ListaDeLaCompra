package com.example.listadelacompra.presentation.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.MissingTag
import com.example.listadelacompra.presentation.common.NoFilteredResults
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.RecipeIcon
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.common.plannedDaysText
import com.example.listadelacompra.presentation.common.recipeMeta
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 20.dp

/**
 * Every recipe, with what is missing for it in the reference list and when it is planned this
 * week. The create button of the screen hosting the tabs ([creating]) opens the recipe editor.
 */
@Composable
fun RecipesTab(
    onMenuClick: () -> Unit,
    creating: Boolean,
    onCreatingHandled: () -> Unit,
    onRecipeClick: (Long) -> Unit,
    onCreateRecipe: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(creating) {
        if (creating) {
            onCreatingHandled()
            onCreateRecipe()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = ScreenPadding)) { MenuButton(onMenuClick) }
            Box(modifier = Modifier.padding(horizontal = ScreenPadding)) {
                ScreenTitle(
                    title = stringResource(Res.string.recipes_title),
                    subtitle = stringResource(
                        Res.string.recipes_summary,
                        pluralStringResource(Res.plurals.recipe_count, uiState.totalCount, uiState.totalCount),
                        uiState.plannedCount
                    )
                )
            }
            SearchField(
                uiState.searchQuery,
                viewModel::onSearchQueryChange,
                modifier = Modifier.padding(horizontal = ScreenPadding),
                placeholder = stringResource(Res.string.search_recipes_hint)
            )
            FilterChipRow {
                RecipeFilter.entries.forEach { option ->
                    FilterOptionChip(stringResource(option.labelRes()), uiState.filter == option) {
                        viewModel.onFilterChange(option)
                    }
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 4.dp, bottom = 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (uiState.totalCount == 0) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.no_recipes_yet),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                    )
                }
            } else if (uiState.entries.isEmpty() && uiState.filter == RecipeFilter.ALL) {
                item(key = "no-results") { NoSearchResults(uiState.searchQuery) }
            } else if (uiState.entries.isEmpty() && uiState.hasActiveFilters) {
                item(key = "no-filtered") {
                    NoFilteredResults(stringResource(Res.string.no_recipes_match_filters), viewModel::clearFilters)
                }
            }
            itemsIndexed(uiState.entries, key = { _, entry -> entry.recipe.id }) { index, entry ->
                val recipe = entry.recipe
                ListRow(
                    title = recipe.name,
                    shape = cardShape(index, uiState.entries.size),
                    showDivider = index > 0,
                    onClick = { onRecipeClick(recipe.id) },
                    meta = recipeMeta(recipe),
                    leading = { RecipeIcon() },
                    tags = if ((entry.missingCount != null && recipe.ingredients.isNotEmpty()) || entry.plannedDates.isNotEmpty()) {
                        {
                            MissingTag(entry.missingCount, recipe.ingredients.size)
                            if (entry.plannedDates.isNotEmpty()) {
                                Tag(
                                    plannedDaysText(entry.plannedDates),
                                    Icons.Outlined.CalendarMonth,
                                    colors.primaryContainer,
                                    colors.onPrimaryContainer
                                )
                            }
                        }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

private fun RecipeFilter.labelRes() = when (this) {
    RecipeFilter.ALL -> Res.string.filter_all_recipes
    RecipeFilter.IN_MEAL_PLAN -> Res.string.filter_in_meal_plan
    RecipeFilter.HAVE_EVERYTHING -> Res.string.filter_have_everything
    RecipeFilter.QUICK -> Res.string.filter_quick
}
