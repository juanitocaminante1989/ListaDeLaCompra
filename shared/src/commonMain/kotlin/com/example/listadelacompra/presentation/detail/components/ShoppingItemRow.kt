package com.example.listadelacompra.presentation.detail.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.resources.*
import com.example.listadelacompra.domain.model.ShoppingItem
import com.example.listadelacompra.domain.price.SupermarketItemPrice
import com.example.listadelacompra.presentation.common.ItemPrices
import com.example.listadelacompra.presentation.common.ListRow
import com.example.listadelacompra.presentation.common.RowOptionsMenu
import com.example.listadelacompra.presentation.common.Tag

/**
 * One item of a list as a [ListRow] with its bought check. Consecutive rows form a single card:
 * pass the [shape] matching the row's position and [showDivider] for every row but the first.
 * [categoryName], when given, is shown after the quantity (the flat view, where no group header
 * names it). [supermarketNames] show as tags underneath, so the list tells where each item can be
 * bought, and its [prices] (the first, unfolding the rest) under them. Tapping the row calls [onClick]; the options button offers [onEditClick] and [onRemoveClick],
 * and, when [notified] isn't null, turning the item's notifications on or off ([onNotifiedChange]).
 */
@Composable
fun ShoppingItemRow(
    item: ShoppingItem,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit,
    shape: Shape,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    categoryName: String? = null,
    supermarketNames: List<String> = emptyList(),
    prices: List<SupermarketItemPrice> = emptyList(),
    notified: Boolean? = null,
    onNotifiedChange: (Boolean) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val quantity = pluralStringResource(item.unit.quantityPluralsRes(), item.quantity, item.quantity)
    ListRow(
        title = item.name,
        shape = shape,
        showDivider = showDivider,
        modifier = modifier,
        onClick = onClick,
        meta = if (categoryName != null) stringResource(Res.string.item_quantity_category, quantity, categoryName) else quantity,
        done = item.isChecked,
        leading = { RoundCheck(checked = item.isChecked, onCheckedChange = onCheckedChange) },
        tags = if (supermarketNames.isNotEmpty()) {
            {
                supermarketNames.forEach { name ->
                    Tag(name, Icons.Outlined.Storefront, colors.tertiaryContainer, colors.onTertiaryContainer)
                }
            }
        } else {
            null
        },
        below = if (prices.isNotEmpty()) {
            { ItemPrices(prices, modifier = Modifier.padding(top = 4.dp)) }
        } else {
            null
        },
        trailing = { RowOptionsMenu(onEditClick, onRemoveClick, notified, onNotifiedChange) }
    )
}

private val CheckShape = RoundedCornerShape(9.dp)

/**
 * Soft-cornered check used for items; [contentDescription] labels it when there's no text next to it.
 * With a null [onCheckedChange] it only draws the state, for a parent that handles the toggle.
 */
@Composable
fun RoundCheck(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
                } else {
                    Modifier
                }
            )
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    ) {
        if (checked) {
            Surface(shape = CheckShape, color = colors.primary, contentColor = colors.onPrimary, modifier = Modifier.size(26.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .border(2.dp, colors.outline, CheckShape)
            )
        }
    }
}
