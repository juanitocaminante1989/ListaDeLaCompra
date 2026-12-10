package com.example.listadelacompra.presentation.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.price.SupermarketItemPrice
import com.example.listadelacompra.presentation.itemdetail.components.euros
import com.example.listadelacompra.presentation.itemdetail.formatEuros
import com.example.listadelacompra.presentation.itemdetail.components.sizeText
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * An item's prices in its supermarkets, as given (the first is the one to show): only the first,
 * "Mercadona · 1,25 €", and when there are more a button that unfolds every one with its size and
 * price per kilo, and folds them again. Nothing when there is no price. Whether it is unfolded
 * survives scrolling away and back.
 */
@Composable
fun ItemPrices(prices: List<SupermarketItemPrice>, modifier: Modifier = Modifier) {
    if (prices.isEmpty()) return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val shown = if (expanded) prices else prices.take(1)
        shown.forEach { price ->
            Text(
                text = priceLine(price, detailed = expanded),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.primary,
                maxLines = if (expanded) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (prices.size > 1) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            ) {
                Text(
                    text = if (expanded) {
                        stringResource(Res.string.item_prices_hide)
                    } else {
                        stringResource(Res.string.item_prices_more, prices.size - 1)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** "Mercadona · 1,25 €", and when [detailed] also the size and price per kilo known: "· 500 g · 2,50 €/kg". */
@Composable
private fun priceLine(price: SupermarketItemPrice, detailed: Boolean): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    val parts = buildList {
        add(price.supermarketName)
        add(euros(price.price.amount))
        if (detailed) {
            price.price.grams?.let { add(sizeText(it)) }
            price.price.pricePerKilogram?.let { add(stringResource(Res.string.price_per_kg, formatEuros(it, separator))) }
        }
    }
    return parts.joinToString(" · ")
}
