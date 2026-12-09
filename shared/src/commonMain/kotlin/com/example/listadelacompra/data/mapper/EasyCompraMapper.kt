package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.remote.EcProduct
import com.example.listadelacompra.domain.model.ItemPrice
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.StoreProduct
import kotlinx.datetime.LocalDate
import kotlin.math.roundToLong

/**
 * The product as the app uses it, from the catalog of the chain [chain] copied on [date]; null
 * without a name. Its price is null when it has none or it isn't positive; its size comes from
 * the price per kilo, litre or 100 g, and is unknown (a price per unit) for other formats.
 * Leftover HTML (`&nbsp;`) and repeated spaces in the name are cleaned up.
 */
fun EcProduct.toStoreProduct(chain: String, date: LocalDate): StoreProduct? {
    val cleanName = name?.cleaned()?.takeIf { it.isNotEmpty() } ?: return null
    val amount = unitPrice?.takeIf { it > 0 && it.isFinite() }
    return StoreProduct(
        id = id,
        chain = chain,
        name = cleanName,
        brand = brand?.cleaned()?.takeIf { it.isNotEmpty() },
        barcode = ean?.trim()?.takeIf { code -> code.isNotEmpty() && code.all { it in '0'..'9' } },
        price = amount?.let { ItemPrice(it, grams(it), date) },
        nutrition = NutritionFacts(
            energyKcal = energyKcal.valid(),
            fat = fat.valid(),
            saturatedFat = saturatedFat.valid(),
            carbohydrates = carbohydrates.valid(),
            sugars = sugars.valid(),
            proteins = proteins.valid(),
            salt = salt.valid()
        )
    )
}

/**
 * The grams (or ml) that [amount] buys, worked out from the price per kilo, litre or 100 g:
 * 1,05 € at 1,40 €/kg is 750 g. Null when the format is per unit, dozen or unknown.
 */
private fun EcProduct.grams(amount: Double): Double? {
    val perPrice = referencePrice?.takeIf { it > 0 && it.isFinite() } ?: return null
    val gramsPerFormat = when (referenceFormat?.lowercase()?.replace(Regex("[\\s.]"), "")) {
        "kg", "kilo", "l", "litro" -> 1000.0
        "100g", "100gr", "100ml" -> 100.0
        else -> return null
    }
    val grams = amount / perPrice * gramsPerFormat
    return grams.roundToLong().toDouble().takeIf { it > 0 }
}

private fun Double?.valid(): Double? = this?.takeIf { it >= 0 && it.isFinite() }

private fun String.cleaned(): String =
    replace("&nbsp;", " ").replace("&amp;", "&").replace(Regex("\\s+"), " ").trim()
