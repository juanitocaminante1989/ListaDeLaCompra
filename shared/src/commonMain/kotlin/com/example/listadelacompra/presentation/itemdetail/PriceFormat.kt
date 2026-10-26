package com.example.listadelacompra.presentation.itemdetail

import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlin.math.roundToLong

private val PriceDateFormat = LocalDate.Format {
    day()
    char('/')
    monthNumber()
    char('/')
    year()
}

/** An amount of euros with two decimals and [separator] as decimal mark, without the symbol. */
fun formatEuros(amount: Double, separator: Char): String {
    val cents = (amount * 100).roundToLong()
    return "${cents / 100}$separator${(cents % 100).toString().padStart(2, '0')}"
}

/** "dd/MM/yyyy", the day a price was seen. */
fun formatPriceDate(date: LocalDate): String = date.format(PriceDateFormat)

/**
 * A size in grams (or ml) as typed back into a field: a whole number when it is one, otherwise with
 * [separator] and up to one decimal.
 */
fun formatGramsInput(grams: Double, separator: Char): String = formatNutrient(grams, separator)
