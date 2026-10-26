package com.example.listadelacompra.domain.model

import kotlinx.datetime.LocalDate

/**
 * What an item costs in one supermarket, in euros: [amount] for what is bought there, which weighs
 * [grams] (or holds as many ml) when known; null for a price per unit or a pack of unknown size.
 * [date] is when the price was seen, either on Open Prices or by the user typing it.
 */
data class ItemPrice(
    val amount: Double,
    val grams: Double? = null,
    val date: LocalDate
) {
    /** The price of a kilogram (or litre); null when the size isn't known. */
    val pricePerKilogram: Double?
        get() = grams?.takeIf { it > 0 }?.let { amount * 1000 / it }
}

/**
 * A price shared on Open Prices for a product in a shop: [price] as it was seen, the shop's
 * [storeName] (as on OpenStreetMap, like "Mercadona" or "Dia & go") and [city], and whether it was
 * an offer ([isDiscounted]).
 */
data class StorePrice(
    val price: ItemPrice,
    val storeName: String,
    val city: String? = null,
    val isDiscounted: Boolean = false
)

/**
 * The Open Prices prices of a product, split into those of shops of the supermarket asked about
 * ([inSupermarket]) and those of any other shop ([elsewhere]); each the most recent first.
 */
data class SupermarketPrices(
    val inSupermarket: List<StorePrice>,
    val elsewhere: List<StorePrice>
)

/**
 * A product that has prices on Open Prices, found by name: its barcode [code], [name] and [brand],
 * its size in [grams] (or ml) when known, and how many prices people shared for it ([priceCount]).
 */
data class PriceProduct(
    val code: String,
    val name: String,
    val brand: String? = null,
    val grams: Double? = null,
    val priceCount: Int = 0
)
