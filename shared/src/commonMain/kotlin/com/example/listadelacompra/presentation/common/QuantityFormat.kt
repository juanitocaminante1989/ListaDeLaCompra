package com.example.listadelacompra.presentation.common

import androidx.compose.runtime.Composable
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.presentation.detail.components.quantityPluralsRes
import com.example.listadelacompra.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

/**
 * A quantity that may have decimals, as worked out for a different number of people, with up to
 * one decimal and [separator] as decimal mark: 2.25 is "2,3", 3.0 is "3". Never below "0,1", so
 * a small amount doesn't show as nothing.
 */
fun formatQuantity(value: Double, separator: Char): String {
    val tenths = (value * 10).roundToLong().coerceAtLeast(1)
    val whole = tenths / 10
    val fraction = tenths % 10
    return if (fraction == 0L) "$whole" else "$whole$separator$fraction"
}

/** [quantity] in [unit] as it is shown: "2,3 unidades", "150 gramos". */
@Composable
fun quantityText(unit: ItemUnit, quantity: Double): String {
    val text = formatQuantity(quantity, stringResource(Res.string.decimal_separator).first())
    // Only exactly one takes the singular; "1,5" or "0,5" read as plural.
    val count = if (text == "1") 1 else 2
    return pluralStringResource(unit.quantityPluralsRes(), count, text)
}
