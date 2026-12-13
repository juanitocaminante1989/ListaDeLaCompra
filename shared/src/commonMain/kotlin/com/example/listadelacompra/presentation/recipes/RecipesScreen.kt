package com.example.listadelacompra.presentation.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.presentation.common.FilterChipRow
import com.example.listadelacompra.presentation.common.FilterOptionChip
import com.example.listadelacompra.presentation.common.HeaderButtonShape
import com.example.listadelacompra.presentation.common.MenuButton
import com.example.listadelacompra.presentation.common.NoFilteredResults
import com.example.listadelacompra.presentation.common.NoSearchResults
import com.example.listadelacompra.presentation.common.RecipeArt
import com.example.listadelacompra.presentation.common.SearchField
import com.example.listadelacompra.presentation.common.headerButtonColors
import com.example.listadelacompra.presentation.common.labelRes
import com.example.listadelacompra.presentation.common.plannedDaysText
import com.example.listadelacompra.presentation.common.recipeMeta
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val ScreenPadding = 16.dp

/**
 * Every recipe as a gallery, with what is missing for it in its list (its own, or the reference
 * one while it has none) and when it is planned this week; today's next planned recipe leads, larger. The create button of the screen
 * hosting the tabs ([creating]) opens the recipe editor; the AI button of the header opens the
 * assistant that writes a recipe from free text ([onCreateRecipeWithAssistant]).
 */
@Composable
fun RecipesTab(
    onMenuClick: () -> Unit,
    creating: Boolean,
    onCreatingHandled: () -> Unit,
    onRecipeClick: (Long) -> Unit,
    onCreateRecipe: () -> Unit,
    onCreateRecipeWithAssistant: () -> Unit,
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

    // Today's recipe leads only over the whole collection, and isn't repeated in the gallery.
    val today = uiState.today?.takeIf { !uiState.hasActiveFilters }
    val gallery = uiState.entries.filter { it.recipe.id != today?.entry?.recipe?.id }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MenuButton(onMenuClick)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(Res.string.recipes_title), fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = stringResource(
                                Res.string.recipes_summary,
                                pluralStringResource(Res.plurals.recipe_count, uiState.totalCount, uiState.totalCount),
                                uiState.plannedCount
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onCreateRecipeWithAssistant, colors = headerButtonColors(), shape = HeaderButtonShape) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = stringResource(Res.string.recipe_assistant_action))
                    }
                }
                if (uiState.totalCount > 0) {
                    SearchField(
                        uiState.searchQuery,
                        viewModel::onSearchQueryChange,
                        placeholder = stringResource(Res.string.search_recipes_hint)
                    )
                }
            }
        }
        if (uiState.totalCount > 0) {
            item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                FilterChipRow(horizontalPadding = 0.dp) {
                    RecipeFilter.entries.forEach { option ->
                        FilterOptionChip(stringResource(option.labelRes()), uiState.filter == option) {
                            viewModel.onFilterChange(option)
                        }
                    }
                }
            }
        }
        if (uiState.totalCount == 0) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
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
            item(key = "no-results", span = { GridItemSpan(maxLineSpan) }) { NoSearchResults(uiState.searchQuery) }
        } else if (uiState.entries.isEmpty() && uiState.hasActiveFilters) {
            item(key = "no-filtered", span = { GridItemSpan(maxLineSpan) }) {
                NoFilteredResults(stringResource(Res.string.no_recipes_match_filters), viewModel::clearFilters)
            }
        }
        if (today != null) {
            item(key = "today", span = { GridItemSpan(maxLineSpan) }) {
                TodayCard(today) { onRecipeClick(today.entry.recipe.id) }
            }
        }
        items(gallery, key = { it.recipe.id }) { entry ->
            RecipeTile(entry) { onRecipeClick(entry.recipe.id) }
        }
    }
}

/** Today's next recipe, wide: its picture spot on the left and the meal, name and status. */
@Composable
private fun TodayCard(today: TodayRecipe, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val recipe = today.entry.recipe
    Surface(onClick = onClick, shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(132.dp)) {
            RecipeArt(recipe.id, modifier = Modifier.width(112.dp).fillMaxHeight(), iconSize = 36.dp)
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.today_meal, stringResource(today.meal.labelRes())).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary
                )
                Text(recipe.name, fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(recipeMeta(recipe), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
                MissingLine(today.entry)
            }
        }
    }
}

/** A recipe in the gallery: picture spot with its time, then the name and what it is missing. */
@Composable
private fun RecipeTile(entry: RecipeEntry, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val recipe = entry.recipe
    Surface(onClick = onClick, shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerLowest, modifier = Modifier.heightIn(min = 190.dp)) {
        Column {
            Box {
                RecipeArt(recipe.id, modifier = Modifier.fillMaxWidth().height(96.dp))
                recipe.prepMinutes?.let { minutes ->
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = colors.background.copy(alpha = 0.8f),
                        contentColor = colors.onBackground,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Text(
                            pluralStringResource(Res.plurals.minutes_short, minutes, minutes),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(recipe.name, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                MissingLine(entry)
                if (entry.plannedDates.isNotEmpty()) {
                    Text(
                        plannedDaysText(entry.plannedDates),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** "Lo tienes todo" or "Faltan 2", when there is a list to compare with. */
@Composable
private fun MissingLine(entry: RecipeEntry) {
    val missing = entry.missingCount ?: return
    if (entry.recipe.ingredients.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Text(
        text = if (missing == 0) {
            stringResource(Res.string.have_everything_short)
        } else {
            pluralStringResource(Res.plurals.missing_count_short, missing, missing)
        },
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = if (missing == 0) colors.primary else colors.secondary
    )
}

private fun RecipeFilter.labelRes() = when (this) {
    RecipeFilter.ALL -> Res.string.filter_all_recipes
    RecipeFilter.IN_MEAL_PLAN -> Res.string.filter_in_meal_plan
    RecipeFilter.HAVE_EVERYTHING -> Res.string.filter_have_everything
    RecipeFilter.QUICK -> Res.string.filter_quick
}
