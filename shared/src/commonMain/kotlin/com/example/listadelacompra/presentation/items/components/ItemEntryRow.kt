package com.example.listadelacompra.presentation.items.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import org.jetbrains.compose.resources.stringResource
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.RowOptionsMenu
import com.example.listadelacompra.presentation.common.Tag
import com.example.listadelacompra.presentation.detail.components.labelRes
import com.example.listadelacompra.presentation.items.ItemEntry

/**
 * An item of the items screen: its unit and category, then the lists and supermarkets it is in.
 * The leading icon is tinted while the item has a category. Tapping the row edits it.
 */
@Composable
fun ItemEntryRow(
    entry: ItemEntry,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    shape: Shape,
    showDivider: Boolean
) {
    val item = entry.item
    val colors = MaterialTheme.colorScheme
    ListRow(
        title = item.name,
        shape = shape,
        showDivider = showDivider,
        onClick = onClick,
        meta = stringResource(
            Res.string.item_quantity_category,
            stringResource(item.unit.labelRes()),
            entry.categoryName ?: stringResource(Res.string.category_none)
        ),
        leading = {
            if (entry.categoryName != null) {
                RowIcon(Icons.Outlined.Sell, colors.secondaryContainer, colors.onSecondaryContainer)
            } else {
                RowIcon(Icons.Outlined.Sell, colors.surfaceContainer, colors.onSurfaceVariant)
            }
        },
        tags = {
            entry.listNames.forEach { listName ->
                Tag(listName, Icons.AutoMirrored.Filled.FormatListBulleted, colors.primaryContainer, colors.onPrimaryContainer)
            }
            if (entry.listNames.isEmpty()) {
                Tag(
                    stringResource(Res.string.list_none),
                    Icons.AutoMirrored.Filled.FormatListBulleted,
                    colors.surfaceContainer,
                    colors.onSurfaceVariant
                )
            }
            entry.supermarketNames.forEach { supermarketName ->
                Tag(supermarketName, Icons.Outlined.Storefront, colors.tertiaryContainer, colors.onTertiaryContainer)
            }
        },
        trailing = { RowOptionsMenu(onEditClick = onClick, onDeleteClick = onDeleteClick) }
    )
}
