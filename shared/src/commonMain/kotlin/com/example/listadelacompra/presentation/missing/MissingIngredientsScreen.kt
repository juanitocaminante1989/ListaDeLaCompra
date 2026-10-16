package com.example.listadelacompra.presentation.missing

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.recipe.IngredientNeed
import com.example.listadelacompra.domain.recipe.IngredientStatus
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.ListSelector
import com.example.listadelacompra.presentation.common.plannedDaysText
import com.example.listadelacompra.presentation.common.weekRangeText
import com.example.listadelacompra.presentation.detail.components.RoundCheck
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.ShoppingList
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.common.ProgressRing
import com.example.listadelacompra.presentation.common.RingSegment
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.common.SegmentedTabs

private val ScreenPadding = 20.dp

/**
 * Every item the recipes of the week starting on [weekStart] need, adding up their quantities,
 * split into missing in the reference list, in it and already bought. The missing ones that stay
 * checked are added to the list at once.
 */
@Composable
fun MissingIngredientsScreen(
    weekStart: LocalDate,
    onBackClick: () -> Unit,
    viewModel: MissingIngredientsViewModel = koinViewModel(parameters = { parametersOf(weekStart) })
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            val list = uiState.referenceList
            if (list != null && uiState.missingNeeds.isNotEmpty()) {
                AddMissingBar(uiState, list, viewModel::selectReferenceList, viewModel::addCheckedToList)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BackButton(onBackClick)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(Res.string.missing_title), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                weekRangeText(weekStart),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    val list = uiState.referenceList
                    if (list == null) {
                        Text(stringResource(Res.string.no_lists_hint), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    } else if (uiState.hasPlannedRecipes) {
                        NeedsSummary(uiState.counts, list.name)
                        SegmentedTabs(
                            labels = listOf(stringResource(Res.string.view_by_recipe), stringResource(Res.string.view_by_ingredient)),
                            selectedIndex = uiState.view.ordinal,
                            onSelect = { viewModel.onViewChange(MissingView.entries[it]) }
                        )
                        if (uiState.view == MissingView.BY_INGREDIENT) {
                            SegmentedTabs(
                                labels = IngredientStatus.entries.map { status ->
                                    stringResource(
                                        when (status) {
                                            IngredientStatus.MISSING -> Res.string.tab_missing
                                            IngredientStatus.IN_LIST -> Res.string.tab_in_list
                                            IngredientStatus.BOUGHT -> Res.string.tab_bought
                                        },
                                        uiState.counts[status] ?: 0
                                    )
                                },
                                selectedIndex = uiState.status.ordinal,
                                onSelect = { viewModel.onStatusChange(IngredientStatus.entries[it]) }
                            )
                        }
                    }
                }
            }

            val byRecipe = uiState.view == MissingView.BY_RECIPE && uiState.referenceList != null
            val empty = if (byRecipe) uiState.byRecipe.isEmpty() else uiState.groups.isEmpty()
            if (uiState.isLoaded && empty) {
                item(key = "empty") {
                    Text(
                        text = stringResource(
                            when {
                                !uiState.hasPlannedRecipes -> Res.string.meal_plan_empty_week
                                byRecipe -> Res.string.no_missing_ingredients
                                uiState.status == IngredientStatus.MISSING -> Res.string.no_missing_ingredients
                                uiState.status == IngredientStatus.IN_LIST -> Res.string.no_in_list_ingredients
                                else -> Res.string.no_bought_ingredients
                            }
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp)
                    )
                }
            }

            if (byRecipe) {
                items(uiState.byRecipe, key = { "recipe-${it.recipeId}" }) { group ->
                    RecipeNeedsCard(group, uiState.unchecked, viewModel::toggleChecked)
                }
            } else {
                uiState.groups.forEach { group ->
                    item(key = "group-${group.categoryName}") {
                        SectionLabel(
                            text = group.categoryName ?: stringResource(Res.string.category_none),
                            trailing = group.needs.size.toString(),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(group.needs, key = { need -> "need-${need.itemId}" }) { need ->
                        val checkable = uiState.status == IngredientStatus.MISSING && uiState.referenceList != null
                        val checked = need.itemId !in uiState.unchecked
                        ListRow(
                            title = need.name,
                            shape = CardShape,
                            showDivider = false,
                            onClick = if (checkable) ({ viewModel.toggleChecked(need.itemId) }) else null,
                            onClickRole = Role.Checkbox,
                            meta = needSources(need),
                            done = need.status == IngredientStatus.BOUGHT,
                            leading = {
                                if (checkable) {
                                    RoundCheck(checked = checked, onCheckedChange = null)
                                } else {
                                    Box(modifier = Modifier.padding(start = 4.dp))
                                }
                            },
                            trailing = {
                                Text(
                                    text = pluralStringResource(need.unit.quantityPluralsRes(), need.quantity, need.quantity),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * The ring splitting the week's needs into bought (neutral, it's done), in the list and missing,
 * with its legend.
 */
@Composable
private fun NeedsSummary(counts: Map<IngredientStatus, Int>, listName: String) {
    val colors = MaterialTheme.colorScheme
    val bought = counts[IngredientStatus.BOUGHT] ?: 0
    val inList = counts[IngredientStatus.IN_LIST] ?: 0
    val missing = counts[IngredientStatus.MISSING] ?: 0
    val total = (bought + inList + missing).coerceAtLeast(1).toFloat()
    val description = stringResource(Res.string.needs_ring_description, bought, inList, missing)
    Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            ProgressRing(
                segments = listOf(
                    RingSegment(bought / total, colors.outline),
                    RingSegment(inList / total, colors.tertiary),
                    RingSegment(missing / total, colors.secondary)
                ),
                track = colors.surfaceContainerHigh,
                size = 72.dp,
                strokeWidth = 8.dp,
                modifier = Modifier.semantics { contentDescription = description }
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LegendLine(colors.outline, stringResource(Res.string.status_bought), bought)
                LegendLine(colors.tertiary, stringResource(Res.string.in_list_name, listName).replaceFirstChar { it.uppercase() }, inList)
                LegendLine(colors.secondary, stringResource(Res.string.status_missing), missing)
            }
        }
    }
}

@Composable
private fun LegendLine(color: Color, label: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(count.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.ExtraBold)
    }
}

/**
 * A recipe with every item it needs as a chip colored by its status. Missing chips are checks:
 * tapping one keeps it from being added, or adds it again.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeNeedsCard(group: RecipeNeedGroup, unchecked: Set<Long>, onToggle: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(group.recipeName, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text(
                    plannedDaysText(group.dates).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                group.needs.forEach { need ->
                    val quantity = pluralStringResource(need.unit.quantityPluralsRes(), need.quantity, need.quantity)
                    when (need.status) {
                        IngredientStatus.MISSING -> {
                            val checked = need.itemId !in unchecked
                            NeedChip(
                                text = "${need.name} · $quantity",
                                container = if (checked) colors.secondaryContainer else Color.Transparent,
                                content = if (checked) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                border = if (checked) null else BorderStroke(1.5.dp, colors.secondaryContainer),
                                modifier = Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle(need.itemId) })
                            )
                        }
                        IngredientStatus.IN_LIST -> NeedChip(need.name, colors.tertiaryContainer, colors.onTertiaryContainer)
                        IngredientStatus.BOUGHT -> NeedChip(need.name, colors.surfaceContainer, colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun NeedChip(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null
) {
    Surface(shape = RoundedCornerShape(11.dp), color = container, contentColor = content, border = border, modifier = modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
        )
    }
}

/** Floating bar to pick the list and add the missing items still checked to it. */
@Composable
private fun AddMissingBar(
    uiState: MissingIngredientsUiState,
    list: ShoppingList,
    onSelectList: (Long) -> Unit,
    onAdd: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val count = uiState.checkedMissing.size
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        shadowElevation = 12.dp,
        modifier = Modifier
            .navigationBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Res.string.compare_with_list),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )
                ListSelector(uiState.lists, list, onSelectList)
            }
            Button(
                onClick = onAdd,
                enabled = count > 0,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    pluralStringResource(Res.plurals.add_items_to_list_action, count, count, list.name),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(Res.string.quantities_summed_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

/** "Lentejas estofadas (L, D) · Gazpacho (X)": the recipes that need the item and their days. */
@Composable
private fun needSources(need: IngredientNeed): String =
    need.sources.map { stringResource(Res.string.need_source, it.recipeName, plannedDaysText(it.dates)) }.joinToString(" · ")
