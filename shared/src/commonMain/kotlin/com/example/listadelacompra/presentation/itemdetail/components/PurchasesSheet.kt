package com.example.listadelacompra.presentation.itemdetail.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.presentation.common.AppSheet
import com.example.listadelacompra.presentation.common.cardShape
import com.example.listadelacompra.presentation.itemdetail.PurchaseRecord
import com.example.listadelacompra.presentation.itemdetail.formatPurchaseDate
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Every time the item was bought, the most recent first, with the list it was bought in.
 * Each record has a button to delete it through [onDeleteClick].
 */
@Composable
fun PurchasesSheet(purchases: List<PurchaseRecord>, onDeleteClick: (PurchaseRecord) -> Unit, onDismiss: () -> Unit) {
    AppSheet(
        title = stringResource(Res.string.purchases_title),
        onDismiss = onDismiss,
        buttons = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) { Text(stringResource(Res.string.close)) }
        }
    ) {
        Text(
            text = pluralStringResource(Res.plurals.purchase_count, purchases.size, purchases.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column {
            purchases.forEachIndexed { index, purchase ->
                PurchaseRow(purchase, index, purchases.size, onDeleteClick = { onDeleteClick(purchase) })
            }
        }
    }
}

/**
 * One purchase record: when and in which list, with the button to delete it. Consecutive rows
 * form a single card: [index] and [count] give the row's position in it.
 */
@Composable
fun PurchaseRow(purchase: PurchaseRecord, index: Int, count: Int, onDeleteClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = cardShape(index, count),
        color = colors.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (index > 0) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatPurchaseDate(purchase.purchasedAt),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = purchase.listName ?: stringResource(Res.string.purchase_list_deleted),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = stringResource(Res.string.delete_purchase),
                        tint = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
