package com.example.listadelacompra.presentation.itemdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.itemdetail.components.PurchasesSheet
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private val ScreenPadding = 20.dp

/**
 * Detail of an item of a list: its category, supermarkets, quantity and when it was last bought,
 * with a button to see every purchase. Goes back by itself if the item leaves the list.
 */
@Composable
fun ItemDetailScreen(
    listId: Long,
    itemId: Long,
    onBackClick: () -> Unit,
    viewModel: ItemDetailViewModel = koinViewModel(parameters = { parametersOf(listId, itemId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    var showPurchases by remember { mutableStateOf(false) }
    // While a record is being confirmed for deletion, it replaces the purchases sheet.
    var purchaseToDelete by remember { mutableStateOf<PurchaseRecord?>(null) }

    val itemGone = uiState.isLoaded && uiState.item == null
    LaunchedEffect(itemGone) {
        if (itemGone) onBackClick()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = ScreenPadding, end = ScreenPadding, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BackButton(onBackClick)
            val item = uiState.item ?: return@Column
            ScreenTitle(title = item.name, subtitle = uiState.listName.ifEmpty { null })
            DetailsCard(uiState)
            FilledTonalButton(
                onClick = { showPurchases = true },
                enabled = uiState.purchases.isNotEmpty(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(Res.string.see_all_purchases), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }

    val pendingDelete = purchaseToDelete
    if (pendingDelete != null) {
        ConfirmSheet(
            title = stringResource(Res.string.delete_purchase_title),
            message = stringResource(Res.string.delete_purchase_message, formatPurchaseDate(pendingDelete.purchasedAt)),
            onConfirm = {
                viewModel.onDeletePurchase(pendingDelete.id)
                purchaseToDelete = null
                // Nothing left to show once the last record is gone.
                if (uiState.purchases.size <= 1) showPurchases = false
            },
            onDismiss = { purchaseToDelete = null }
        )
    } else if (showPurchases && uiState.purchases.isNotEmpty()) {
        PurchasesSheet(
            purchases = uiState.purchases,
            onDeleteClick = { purchaseToDelete = it },
            onDismiss = { showPurchases = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsCard(uiState: ItemDetailUiState) {
    val item = uiState.item ?: return
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            DetailRow(Icons.Outlined.Category, stringResource(Res.string.item_category_hint), showDivider = false) {
                DetailValue(uiState.categoryName ?: stringResource(Res.string.category_none))
            }
            DetailRow(Icons.Outlined.Storefront, stringResource(Res.string.item_supermarkets_hint)) {
                if (uiState.supermarketNames.isEmpty()) {
                    DetailValue(stringResource(Res.string.supermarket_none))
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        uiState.supermarketNames.forEach { name ->
                            Tag(name, Icons.Outlined.Storefront, colors.tertiaryContainer, colors.onTertiaryContainer)
                        }
                    }
                }
            }
            DetailRow(Icons.Outlined.Scale, stringResource(Res.string.item_detail_units)) {
                DetailValue(pluralStringResource(item.unit.quantityPluralsRes(), item.quantity, item.quantity))
            }
            DetailRow(Icons.Outlined.History, stringResource(Res.string.item_detail_last_purchase)) {
                val last = uiState.lastPurchase
                if (last == null) {
                    DetailValue(stringResource(Res.string.item_never_bought))
                } else {
                    DetailValue(formatPurchaseDate(last.purchasedAt))
                    Text(
                        text = stringResource(
                            Res.string.purchase_in_list,
                            last.listName ?: stringResource(Res.string.purchase_list_deleted),
                            pluralStringResource(Res.plurals.purchase_count, uiState.purchases.size, uiState.purchases.size)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            DetailRow(Icons.Outlined.Event, stringResource(Res.string.item_detail_created)) {
                DetailValue(formatPurchaseDate(item.createdAt))
            }
        }
    }
}

/** One labelled section of the details card, with its icon on the left. */
@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    showDivider: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (showDivider) {
        HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp).size(20.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun DetailValue(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge)
}
