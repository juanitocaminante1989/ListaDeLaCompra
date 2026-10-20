package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.remote.OffProduct
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The product as the app keeps it; null when it has no barcode or no name, since it couldn't be
 * told apart or linked. Line breaks and repeated spaces in the name are collapsed.
 */
fun OffProduct.toDomain(): NutritionProduct? {
    val code = code?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val name = productName?.collapseSpaces()?.takeIf { it.isNotEmpty() } ?: return null
    return NutritionProduct(
        code = code,
        name = name,
        brand = brands.names().firstOrNull(),
        nutrition = nutriments?.toNutritionFacts() ?: NutritionFacts(),
        stores = stores.names()
    )
}

/** The names in a list or in a comma-separated text, without blanks or repeats. */
private fun JsonElement?.names(): List<String> {
    val raw = when (this) {
        is JsonArray -> mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        is JsonPrimitive -> contentOrNull?.split(',').orEmpty()
        else -> emptyList()
    }
    return raw.map { it.collapseSpaces() }.filter { it.isNotEmpty() }.distinct()
}

private fun JsonObject.toNutritionFacts() = NutritionFacts(
    energyKcal = per100g("energy-kcal"),
    fat = per100g("fat"),
    saturatedFat = per100g("saturated-fat"),
    carbohydrates = per100g("carbohydrates"),
    sugars = per100g("sugars"),
    fiber = per100g("fiber"),
    proteins = per100g("proteins"),
    salt = per100g("salt")
)

/** The value of [nutrient] per 100 g; null if missing, not a number or negative. */
private fun JsonObject.per100g(nutrient: String): Double? =
    (get("${nutrient}_100g") as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()?.takeIf { it >= 0 && it.isFinite() }

private fun String.collapseSpaces() = trim().replace(Regex("\\s+"), " ")
