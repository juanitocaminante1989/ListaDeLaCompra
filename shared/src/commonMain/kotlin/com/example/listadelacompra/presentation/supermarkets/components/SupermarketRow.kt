package com.example.listadelacompra.presentation.supermarkets.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.Supermarket
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowIcon
import com.example.listadelacompra.presentation.common.RowOptionsMenu

/** A supermarket with how many items it has; tapping it opens its editor. */
@Composable
fun SupermarketRow(
    supermarket: Supermarket,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    shape: Shape,
    showDivider: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val itemCount = supermarket.itemIds.size
    ListRow(
        title = supermarket.name,
        shape = shape,
        showDivider = showDivider,
        onClick = onEditClick,
        meta = if (itemCount == 0) {
            stringResource(Res.string.category_no_items)
        } else {
            pluralStringResource(Res.plurals.item_count, itemCount, itemCount)
        },
        leading = { RowIcon(Icons.Outlined.Storefront, colors.tertiaryContainer, colors.onTertiaryContainer) },
        trailing = { RowOptionsMenu(onEditClick, onDeleteClick) }
    )
}
