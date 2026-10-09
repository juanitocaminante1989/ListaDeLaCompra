package com.example.listadelacompra.presentation.lists.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.lists.ShoppingListEntry

@Composable
fun ShoppingListRow(
    entry: ShoppingListEntry,
    onClick: () -> Unit,
    onPendingClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    shape: Shape,
    showDivider: Boolean
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = shape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (showDivider) {
                HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .clickable(onClick = onClick)
                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.shoppingList.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (entry.itemCount == 0) {
                            stringResource(Res.string.list_no_items)
                        } else {
                            stringResource(Res.string.list_progress, entry.checkedCount, entry.itemCount)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.edit), tint = colors.onSurfaceVariant)
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(Res.string.delete), tint = colors.onSurfaceVariant)
                }
            }
            // An empty list has nothing to summarise; its subtitle already says so.
            if (entry.itemCount > 0) {
                PendingSummary(entry, onClick = onPendingClick)
            }
        }
    }
}

/**
 * The first few items of the list that are still to buy, and how many more there are.
 * Tapping it calls [onClick] only when [ShoppingListEntry.canOpenPendingSheet] allows it.
 */
@Composable
private fun PendingSummary(entry: ShoppingListEntry, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = entry.canOpenPendingSheet, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (entry.pendingCount == 0) {
                SummaryNote(stringResource(Res.string.no_pending_items))
            } else {
                Text(
                    text = stringResource(Res.string.list_pending_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )
                entry.pendingPreview.forEach { PendingItemLine(it) }
                val remaining = entry.pendingCount - entry.pendingPreview.size
                if (remaining > 0) {
                    SummaryNote(pluralStringResource(Res.plurals.list_pending_more, remaining, remaining))
                }
            }
        }
    }
}

@Composable
fun PendingItemLine(item: ShoppingItem) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(colors.primary)
        )
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = pluralStringResource(item.unit.quantityPluralsRes(), item.quantity, item.quantity),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun SummaryNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
