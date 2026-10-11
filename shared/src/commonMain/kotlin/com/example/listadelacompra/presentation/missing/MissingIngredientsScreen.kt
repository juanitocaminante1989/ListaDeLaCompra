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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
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
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SectionHeader
import com.example.listadelacompra.presentation.common.cardShape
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
            if (list != null && uiState.status == IngredientStatus.MISSING && uiState.groups.isNotEmpty()) {
                val count = uiState.checkedMissing.size
                Surface(color = colors.background) {
                    Column {
                        HorizontalDivider(color = colors.surfaceContainer)
                        Column(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(horizontal = ScreenPadding, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                onClick = viewModel::addCheckedToList,
                                enabled = count > 0,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text(
                                    pluralStringResource(Res.plurals.add_items_to_list_action, count, count, list.name),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = stringResource(Res.string.quantities_summed_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    BackButton(onBackClick)
                    ScreenTitle(
                        title = stringResource(Res.string.missing_title),
                        subtitle = stringResource(Res.string.missing_subtitle, weekRangeText(weekStart))
                    )
                    val list = uiState.referenceList
                    if (list == null) {
                        Text(stringResource(Res.string.no_lists_hint), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(Res.string.compare_with_list),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            ListSelector(uiState.lists, list, viewModel::selectReferenceList)
                        }
                        StatusTabs(uiState.status, uiState.counts, viewModel::onStatusChange)
                    }
                }
            }

            if (uiState.isLoaded && uiState.groups.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(
                            when {
                                !uiState.hasPlannedRecipes -> Res.string.meal_plan_empty_week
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

            uiState.groups.forEach { group ->
                item(key = "group-${group.categoryName}") {
                    SectionHeader(
                        title = group.categoryName ?: stringResource(Res.string.category_none),
                        trailing = group.needs.size.toString(),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                itemsIndexed(group.needs, key = { _, need -> "need-${need.itemId}" }) { index, need ->
                    val checkable = uiState.status == IngredientStatus.MISSING && uiState.referenceList != null
                    val checked = need.itemId !in uiState.unchecked
                    ListRow(
                        title = need.name,
                        shape = cardShape(index, group.needs.size),
                        showDivider = index > 0,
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

/** "Lentejas estofadas (L, D) · Gazpacho (X)": the recipes that need the item and their days. */
@Composable
private fun needSources(need: IngredientNeed): String =
    need.sources.map { stringResource(Res.string.need_source, it.recipeName, plannedDaysText(it.dates)) }.joinToString(" · ")

/** Segmented tabs to see the missing ingredients, those in the list or those already bought. */
@Composable
private fun StatusTabs(selected: IngredientStatus, counts: Map<IngredientStatus, Int>, onSelect: (IngredientStatus) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IngredientStatus.entries.forEach { status ->
                val isSelected = status == selected
                val count = counts[status] ?: 0
                Surface(
                    onClick = { onSelect(status) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) colors.surfaceContainerLowest else colors.surfaceContainer,
                    contentColor = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(
                                when (status) {
                                    IngredientStatus.MISSING -> Res.string.tab_missing
                                    IngredientStatus.IN_LIST -> Res.string.tab_in_list
                                    IngredientStatus.BOUGHT -> Res.string.tab_bought
                                },
                                count
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
