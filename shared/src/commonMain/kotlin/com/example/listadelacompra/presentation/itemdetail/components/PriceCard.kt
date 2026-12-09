package com.example.listadelacompra.presentation.itemdetail.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.presentation.common.CardShape
import com.example.listadelacompra.presentation.itemdetail.PriceSource
import com.example.listadelacompra.presentation.itemdetail.formatEuros
import com.example.listadelacompra.presentation.itemdetail.formatNutrient
import com.example.listadelacompra.presentation.itemdetail.formatPriceDate
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * A row per supermarket where the item is sold with its price there (and whether it comes from
 * EasyCompra), or that it has none; tapping one opens [onClick] to set it. With no supermarkets, tells how to add them.
 */
@Composable
fun PriceCard(prices: List<PriceSource>, onClick: (PriceSource) -> Unit) {
    val colors = MaterialTheme.colorScheme
    if (prices.isEmpty()) {
        Text(
            stringResource(Res.string.price_no_supermarkets),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        return
    }
    Surface(shape = CardShape, color = colors.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column {
            prices.forEachIndexed { index, source ->
                if (index > 0) HorizontalDivider(color = colors.surfaceContainer, modifier = Modifier.padding(horizontal = 16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onClick(source) }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            source.supermarketName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        source.price?.let {
                            // A price kept up to date from EasyCompra says so, next to the day it is from.
                            val fromStore = stringResource(Res.string.price_from_store).takeIf { source.storeLink?.priceFromStore == true }
                            Text(
                                listOfNotNull(priceDetails(it), fromStore).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    val price = source.price
                    if (price == null) {
                        Text(stringResource(Res.string.price_none), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    } else {
                        Text(euros(price.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

/** An amount of euros, with the symbol where the language puts it. */
@Composable
fun euros(amount: Double): String =
    stringResource(Res.string.price_euros, formatEuros(amount, stringResource(Res.string.decimal_separator).first()))

/** The size the price is for, the price per kilo and the day it was seen, those known: "500 g · 3,98 €/kg · 04/06/2024". */
@Composable
fun priceDetails(price: ItemPrice): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    val parts = buildList {
        price.grams?.let { add(sizeText(it)) }
        price.pricePerKilogram?.let { add(stringResource(Res.string.price_per_kg, formatEuros(it, separator))) }
        add(formatPriceDate(price.date))
    }
    return parts.joinToString(" · ")
}

/** A size in grams (or ml): "500 g", or in kilos from 1000 g on ("1,5 kg"). */
@Composable
fun sizeText(grams: Double): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    return if (grams >= 1000) {
        stringResource(Res.string.price_size_kg, formatNutrient(grams / 1000, separator))
    } else {
        stringResource(Res.string.price_size_g, formatNutrient(grams, separator, wholeNumber = true))
    }
}
