package com.example.listadelacompra.presentation.purchases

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
import androidx.compose.material.icons.outlined.ShoppingCart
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
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.itemdetail.formatPurchaseDate
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Every item that has been bought, by name or by how many times; tapping one opens its records. */
@Composable
fun PurchaseRecordsScreen(
    onBackClick: () -> Unit,
    onItemClick: (Long) -> Unit,
    viewModel: PurchaseRecordsViewModel = koinViewModel()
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
                                options = PurchaseRecordsSort.entries,
                                label = { it.labelRes() },
                                shortLabel = { it.shortLabelRes() },
                                onSortChange = viewModel::onSortChange
                            )
                        }
                    }
                    ScreenTitle(
                        title = stringResource(Res.string.purchases_title),
                        subtitle = if (items.isEmpty()) null else pluralStringResource(Res.plurals.item_count, items.size, items.size)
                    )
                }
            }
            if (uiState.isLoaded && items.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.purchase_records_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
            }
            itemsIndexed(items, key = { _, it -> it.itemId }) { index, item ->
                val count = pluralStringResource(Res.plurals.purchase_count, item.purchaseCount, item.purchaseCount)
                ListRow(
                    title = item.name,
                    shape = cardShape(index, items.size),
                    showDivider = index > 0,
                    onClick = { onItemClick(item.itemId) },
                    meta = "$count · " + stringResource(Res.string.last_purchase_on, formatPurchaseDate(item.lastPurchasedAt)),
                    leading = { RowIcon(Icons.Outlined.ShoppingCart, colors.secondaryContainer, colors.onSecondaryContainer) },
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

private fun PurchaseRecordsSort.labelRes() = when (this) {
    PurchaseRecordsSort.NAME_ASCENDING -> Res.string.sort_name_ascending
    PurchaseRecordsSort.NAME_DESCENDING -> Res.string.sort_name_descending
    PurchaseRecordsSort.MOST_PURCHASES -> Res.string.sort_most_purchases
    PurchaseRecordsSort.FEWEST_PURCHASES -> Res.string.sort_fewest_purchases
}

private fun PurchaseRecordsSort.shortLabelRes() = when (this) {
    PurchaseRecordsSort.NAME_ASCENDING -> Res.string.sort_short_ascending
    PurchaseRecordsSort.NAME_DESCENDING -> Res.string.sort_short_descending
    PurchaseRecordsSort.MOST_PURCHASES -> Res.string.sort_short_most_purchases
    PurchaseRecordsSort.FEWEST_PURCHASES -> Res.string.sort_short_fewest_purchases
}
