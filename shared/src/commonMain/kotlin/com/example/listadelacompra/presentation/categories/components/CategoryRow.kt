package com.example.listadelacompra.presentation.categories.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.presentation.categories.CategoryEntry
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.RowOptionsMenu

/** A category with how many items use it; tapping it renames it. */
@Composable
fun CategoryRow(
    entry: CategoryEntry,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    shape: Shape,
    showDivider: Boolean
) {
    val colors = MaterialTheme.colorScheme
    ListRow(
        title = entry.category.name,
        shape = shape,
        showDivider = showDivider,
        onClick = onEditClick,
        meta = if (entry.itemCount == 0) {
            stringResource(Res.string.category_no_items)
        } else {
            pluralStringResource(Res.plurals.item_count, entry.itemCount, entry.itemCount)
        },
        leading = { RowIcon(Icons.Outlined.Sell, colors.secondaryContainer, colors.onSecondaryContainer) },
        trailing = { RowOptionsMenu(onEditClick, onDeleteClick) }
    )
}
