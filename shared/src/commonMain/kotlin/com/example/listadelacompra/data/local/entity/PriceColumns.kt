package com.example.listadelacompra.data.local.entity

/**
 * What an item costs in a supermarket, as columns embedded in `supermarket_items`: [price] in euros
 * for a pack of [priceGrams] g or ml (null when per unit), seen on [priceDate] (days since
 * 1970-01-01). All nullable, so rows without a price keep them empty.
 */
data class PriceColumns(
    val price: Double? = null,
    val priceGrams: Double? = null,
    val priceDate: Long? = null
)
