package com.example.listadelacompra.presentation.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.presentation.common.BackButton
import com.example.listadelacompra.presentation.common.ConfirmSheet
import com.example.listadelacompra.presentation.common.ScreenTitle
import com.example.listadelacompra.presentation.common.SectionLabel
import com.example.listadelacompra.presentation.detail.components.labelRes
import com.example.listadelacompra.presentation.itemdetail.PurchaseRecord
import com.example.listadelacompra.presentation.itemdetail.components.PurchaseRow
import com.example.listadelacompra.presentation.itemdetail.formatPurchaseDate
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Which confirmation the item's records screen has open, if any. */
private sealed interface PurchasesDialogState {
    data object None : PurchasesDialogState
    data class DeleteOne(val purchase: PurchaseRecord) : PurchasesDialogState
    data object DeleteAll : PurchasesDialogState
}

private val ScreenPadding = 20.dp

/**
 * The item [itemId] and every time it was bought, the most recent first. Records can be deleted one
 * by one or all at once; once none is left, or the item is gone, the screen goes back by itself.
 */
@Composable
fun ItemPurchasesScreen(
    itemId: Long,
    onBackClick: () -> Unit,
    viewModel: ItemPurchasesViewModel = koinViewModel(parameters = { parametersOf(itemId) })
) {
    val uiState by viewModel.uiState.collectAsState()
    var dialogState by remember { mutableStateOf<PurchasesDialogState>(PurchasesDialogState.None) }
    val colors = MaterialTheme.colorScheme
    val purchases = uiState.purchases

    val nothingLeft = uiState.isLoaded && (uiState.item == null || purchases.isEmpty())
    LaunchedEffect(nothingLeft) {
        if (nothingLeft) onBackClick()
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (purchases.isNotEmpty()) {
                Button(
                    onClick = { dialogState = PurchasesDialogState.DeleteAll },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.errorContainer, contentColor = colors.onErrorContainer),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp, top = 8.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        stringResource(Res.string.delete_all_purchases),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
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
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                    BackButton(onBackClick)
                    val item = uiState.item ?: return@Column
                    ScreenTitle(
                        title = item.name,
                        subtitle = listOf(
                            uiState.categoryName ?: stringResource(Res.string.category_none),
                            stringResource(item.unit.labelRes())
                        ).joinToString(" · ")
                    )
                    SectionLabel(
                        text = stringResource(Res.string.purchases_title),
                        trailing = pluralStringResource(Res.plurals.purchase_count, purchases.size, purchases.size),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            itemsIndexed(purchases, key = { _, it -> it.id }) { index, purchase ->
                PurchaseRow(purchase, index, purchases.size, onDeleteClick = { dialogState = PurchasesDialogState.DeleteOne(purchase) })
            }
        }
    }

    when (val state = dialogState) {
        is PurchasesDialogState.None -> Unit

        is PurchasesDialogState.DeleteOne -> ConfirmSheet(
            title = stringResource(Res.string.delete_purchase_title),
            message = stringResource(Res.string.delete_purchase_message, formatPurchaseDate(state.purchase.purchasedAt)),
            onConfirm = {
                viewModel.onDeletePurchase(state.purchase.id)
                dialogState = PurchasesDialogState.None
            },
            onDismiss = { dialogState = PurchasesDialogState.None }
        )

        is PurchasesDialogState.DeleteAll -> ConfirmSheet(
            title = stringResource(Res.string.delete_all_purchases_title),
            message = stringResource(Res.string.delete_all_purchases_message, uiState.item?.name.orEmpty()),
            confirmLabel = stringResource(Res.string.delete_all_purchases),
            onConfirm = {
                viewModel.onDeleteAll()
                dialogState = PurchasesDialogState.None
            },
            onDismiss = { dialogState = PurchasesDialogState.None }
        )
    }
}
