package com.example.listadelacompra.presentation.restock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SortMenuButton
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The items about to run out, computed like the purchase reminders: the soonest due first, overdue
 * ones marked, and the lists where each is already pending. Those marked as bought go last, marked
 * as bought instead of overdue. They can be ordered by name instead, bought ones still last.
 * Tapping one opens its detail.
 */
@Composable
fun RestockScreen(
    onBackClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    viewModel: RestockViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = MaterialTheme.colorScheme
    val items = uiState.items

    Scaffold(containerColor = colors.background) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            item(key = "header") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BackButton(onBackClick)
                        Spacer(modifier = Modifier.weight(1f))
                        if (items.size > 1) {
                            SortMenuButton(
                                sort = uiState.sort,
                                options = RestockSort.entries,
                                label = { it.labelRes() },
                                shortLabel = { it.shortLabelRes() },
                                onSortChange = viewModel::onSortChange
                            )
                        }
                    }
                    ScreenTitle(
                        title = stringResource(Res.string.restock_title),
                        subtitle = stringResource(Res.string.restock_subtitle)
                    )
                }
            }
            if (uiState.isLoaded && items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.restock_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
            }
            itemsIndexed(items, key = { _, it -> it.itemId }) { index, item ->
                val forecast = item.forecast
                val overdue = item.isOverdue
                val dueText = when {
                    forecast.daysLeft > 0 -> pluralStringResource(Res.plurals.next_purchase_in, forecast.daysLeft, forecast.daysLeft)
                    forecast.daysLeft == 0 -> stringResource(Res.string.next_purchase_today)
                    else -> pluralStringResource(Res.plurals.next_purchase_overdue, -forecast.daysLeft, -forecast.daysLeft)
                }
                val everyText = pluralStringResource(Res.plurals.bought_every, forecast.intervalDays, forecast.intervalDays)
                ListRow(
                    title = item.name,
                    shape = cardShape(index, items.size),
                    showDivider = index > 0,
                    onClick = { onItemClick(item.itemId) },
                    // A bought item isn't due: when it was due would only contradict that.
                    meta = if (item.isBought) everyText else "$dueText · $everyText",
                    leading = {
                        if (overdue) {
                            RowIcon(Icons.Outlined.WarningAmber, colors.errorContainer, colors.onErrorContainer)
                        } else if (item.isBought) {
                            RowIcon(Icons.Outlined.CheckCircle, colors.primaryContainer, colors.onPrimaryContainer)
                        } else {
                            RowIcon(Icons.Outlined.Inventory2, colors.secondaryContainer, colors.onSecondaryContainer)
                        }
                    },
                    tags = if (overdue || item.isBought || item.pendingListNames.isNotEmpty()) {
                        {
                            if (item.isBought) {
                                Tag(
                                    text = stringResource(Res.string.restock_bought),
                                    icon = Icons.Outlined.CheckCircle,
                                    container = colors.primaryContainer,
                                    content = colors.onPrimaryContainer
                                )
                            }
                            if (overdue) {
                                Tag(
                                    text = stringResource(Res.string.restock_overdue),
                                    icon = Icons.Outlined.WarningAmber,
                                    container = colors.errorContainer,
                                    content = colors.onErrorContainer
                                )
                            }
                            if (item.pendingListNames.isNotEmpty()) {
                                Tag(
                                    text = stringResource(Res.string.restock_pending_in, item.pendingListNames.joinToString(", ")),
                                    icon = Icons.AutoMirrored.Outlined.ListAlt,
                                    container = colors.surfaceContainerHigh,
                                    content = colors.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        null
                    },
                    trailing = {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                )
            }
        }
    }
}

private fun RestockSort.labelRes() = when (this) {
    RestockSort.SOONEST_FIRST -> Res.string.sort_soonest_restock
    RestockSort.NAME_ASCENDING -> Res.string.sort_name_ascending
    RestockSort.NAME_DESCENDING -> Res.string.sort_name_descending
}

private fun RestockSort.shortLabelRes() = when (this) {
    RestockSort.SOONEST_FIRST -> Res.string.sort_short_soonest_restock
    RestockSort.NAME_ASCENDING -> Res.string.sort_short_ascending
    RestockSort.NAME_DESCENDING -> Res.string.sort_short_descending
}
