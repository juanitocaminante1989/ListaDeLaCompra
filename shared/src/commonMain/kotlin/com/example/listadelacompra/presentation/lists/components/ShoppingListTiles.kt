package com.example.listadelacompra.presentation.lists.components

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.price.ListTotal
import com.example.listadelacompra.presentation.common.ProgressRing
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.presentation.itemdetail.formatEuros
import com.example.listadelacompra.presentation.lists.ShoppingListEntry
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val TileShape = RoundedCornerShape(24.dp)

/** The actions every list tile offers from its ⋮ button. */
class ListActions(
    val onClick: () -> Unit,
    val onPendingClick: () -> Unit,
    val onPinClick: () -> Unit,
    val onEditClick: () -> Unit,
    val onDeleteClick: () -> Unit
)

/**
 * The list being shopped (or the pinned one), shown large in the primary color: its progress ring
 * and the first items still to buy.
 */
@Composable
fun FeaturedListTile(entry: ShoppingListEntry, actions: ListActions) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = actions.onClick,
        shape = TileShape,
        color = colors.primary,
        contentColor = colors.onPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 16.dp, bottom = 18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (entry.isPinned) {
                            Icon(
                                Icons.Outlined.PushPin,
                                contentDescription = null,
                                tint = colors.onPrimary.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = stringResource(if (entry.isPinned) Res.string.list_pinned else Res.string.list_in_progress),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimary.copy(alpha = 0.7f)
                        )
                    }
                    Text(
                        text = entry.shoppingList.name,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ListRing(entry, color = colors.onPrimary, track = colors.onPrimary.copy(alpha = 0.15f), size = 56)
                ListOptionsMenu(entry, actions, tint = colors.onPrimary)
            }
            Text(
                // A pinned list is featured even with nothing left to buy.
                text = if (entry.pendingCount == 0) {
                    stringResource(Res.string.no_pending_items)
                } else {
                    entry.pendingPreview.joinToString(" · ") { it.name } + moreSuffix(entry)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 14.dp, end = 12.dp)
            )
            PendingCost(entry.pendingCost, color = colors.onPrimary.copy(alpha = 0.8f), modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** A list with something to buy, or an empty one, as a half-width tile. */
@Composable
fun ListTile(entry: ShoppingListEntry, actions: ListActions, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = actions.onClick,
        shape = TileShape,
        color = colors.surfaceContainerLowest,
        modifier = modifier.heightIn(min = 150.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                ListRing(entry, color = colors.secondary, track = colors.surfaceContainerHigh, size = 44)
                Box(modifier = Modifier.weight(1f))
                ListOptionsMenu(entry, actions, tint = colors.onSurfaceVariant)
            }
            Column(modifier = Modifier.padding(top = 18.dp, end = 12.dp)) {
                Text(
                    text = entry.shoppingList.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (entry.itemCount == 0) {
                        stringResource(Res.string.list_no_items)
                    } else {
                        pluralStringResource(Res.plurals.list_pending_short, entry.pendingCount, entry.pendingCount)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                PendingCost(entry.pendingCost, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** A list with everything bought: a slim full-width row. */
@Composable
fun CompletedListRow(entry: ShoppingListEntry, actions: ListActions) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = actions.onClick,
        shape = TileShape,
        color = colors.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = entry.shoppingList.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(Res.string.list_complete),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            ListOptionsMenu(entry, actions, tint = colors.onSurfaceVariant)
        }
    }
}

/** How much of the list is bought, with the count inside when there's room. */
@Composable
private fun ListRing(entry: ShoppingListEntry, color: Color, track: Color, size: Int) {
    val progress = if (entry.itemCount == 0) 0f else entry.checkedCount.toFloat() / entry.itemCount
    val description = stringResource(Res.string.list_progress_bought, entry.checkedCount, entry.itemCount)
    ProgressRing(
        progress = progress,
        color = color,
        track = track,
        size = size.dp,
        modifier = Modifier.semantics { contentDescription = description }
    ) {
        if (size >= 56) {
            Text(
                text = "${entry.checkedCount}/${entry.itemCount}",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
    }
}

@Composable
private fun ListOptionsMenu(entry: ShoppingListEntry, actions: ListActions, tint: Color) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.more_options), tint = tint)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (entry.pendingCount > 0) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.see_pending)) },
                    leadingIcon = { Icon(Icons.Outlined.ShoppingBasket, contentDescription = null) },
                    onClick = {
                        expanded = false
                        actions.onPendingClick()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(if (entry.isPinned) Res.string.unpin_list else Res.string.pin_list)) },
                leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                onClick = {
                    expanded = false
                    actions.onPinClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.modify)) },
                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    actions.onEditClick()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.eliminate)) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                onClick = {
                    expanded = false
                    actions.onDeleteClick()
                }
            )
        }
    }
}

private fun moreSuffix(entry: ShoppingListEntry): String {
    val remaining = entry.pendingCount - entry.pendingPreview.size
    return if (remaining > 0) " · +$remaining" else ""
}

/** One item still to buy, in the summary of a list. */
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

/**
 * What the pending items of a list are reckoned to cost, and how many have no price and are left
 * out; nothing while none has a price.
 */
@Composable
private fun PendingCost(total: ListTotal, color: Color, modifier: Modifier = Modifier) {
    if (total.pricedCount == 0) return
    val separator = stringResource(Res.string.decimal_separator).first()
    val amount = stringResource(Res.string.price_euros, formatEuros(total.total, separator))
    Text(
        text = if (total.unpricedCount > 0) {
            stringResource(Res.string.list_pending_total_unpriced, amount, total.unpricedCount)
        } else {
            stringResource(Res.string.list_pending_total, amount)
        },
        style = MaterialTheme.typography.bodySmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}
