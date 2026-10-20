package com.example.listadelacompra.presentation.itemdetail

import kotlin.math.roundToLong

/**
 * A nutrition value (never negative) as it is shown, with [separator] as decimal mark: energy as a
 * whole number, small amounts (under 1 g) with up to two decimals and the rest with up to one,
 * without trailing zeros.
 */
fun formatNutrient(value: Double, separator: Char, wholeNumber: Boolean = false): String {
    val scale = when {
        wholeNumber -> 1L
        value < 1 -> 100L
        else -> 10L
    }
    val scaled = (value * scale).roundToLong()
    val fraction = (scaled % scale).toString().padStart(scale.toString().length - 1, '0').trimEnd('0')
    return if (fraction.isEmpty()) "${scaled / scale}" else "${scaled / scale}$separator$fraction"
}
