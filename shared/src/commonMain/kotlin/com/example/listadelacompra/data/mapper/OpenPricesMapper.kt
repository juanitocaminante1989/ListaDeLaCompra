package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.remote.OpPrice
import com.example.listadelacompra.data.remote.OpProduct
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.PriceProduct
import com.example.listadelacompra.domain.model.StorePrice
import kotlinx.datetime.LocalDate

/**
 * The price as the app shows it; null when it lacks a positive amount, a valid date or a named
 * shop (online shops have none), or isn't in euros. Its size comes from the product (a pack of
 * 500 g), or is a kilogram for prices by category per kilogram; otherwise it is per unit.
 */
fun OpPrice.toDomain(): StorePrice? {
    val amount = price?.takeIf { it > 0 && it.isFinite() } ?: return null
    if (currency != null && currency != "EUR") return null
    val day = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
    val store = (location?.brand ?: location?.name)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val grams = when {
        product != null -> product.grams()
        pricePer == "KILOGRAM" -> 1000.0
        else -> null
    }
    return StorePrice(
        price = ItemPrice(amount, grams, day),
        storeName = store,
        city = location?.city?.trim()?.takeIf { it.isNotEmpty() },
        isDiscounted = isDiscounted == true
    )
}

/**
 * The product as found by name; null without barcode or name. Its first brand is kept, and line
 * breaks and repeated spaces in the name are collapsed.
 */
fun OpProduct.toPriceProduct(): PriceProduct? {
    val code = code?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val name = productName?.trim()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() } ?: return null
    return PriceProduct(
        code = code,
        name = name,
        brand = brands?.split(',')?.map { it.trim() }?.firstOrNull { it.isNotEmpty() },
        grams = grams(),
        priceCount = priceCount ?: 0
    )
}

/** The product's size in grams (or ml); null when unknown or not a weight or volume. */
private fun OpProduct.grams(): Double? {
    val amount = quantity?.takeIf { it > 0 && it.isFinite() } ?: return null
    return when (quantityUnit?.trim()?.lowercase()) {
        "g", "ml" -> amount
        "kg", "l" -> amount * 1000
        "cl" -> amount * 10
        else -> null
    }
}
