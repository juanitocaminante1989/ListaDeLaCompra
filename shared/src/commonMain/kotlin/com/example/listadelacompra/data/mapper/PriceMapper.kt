package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.PriceColumns
import com.example.listadelacompra.domain.model.ItemPrice
import kotlinx.datetime.LocalDate

/** The price these columns keep; null when there is none. */
fun PriceColumns.toDomain(): ItemPrice? {
    val amount = price ?: return null
    val date = priceDate ?: return null
    return ItemPrice(amount, priceGrams, LocalDate.fromEpochDays(date))
}

/** The columns that keep this price. */
fun ItemPrice.toColumns() = PriceColumns(amount, grams, date.toEpochDays())
