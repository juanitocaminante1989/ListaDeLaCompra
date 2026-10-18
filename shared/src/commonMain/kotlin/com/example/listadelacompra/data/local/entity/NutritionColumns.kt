package com.example.listadelacompra.data.local.entity

/**
 * An Open Food Facts product, as columns embedded in `products` (the item's general product) and in
 * `supermarket_items` (the product of the item in that supermarket): its barcode [offCode], name
 * and brand, and its values per 100 g or ml (kcal and grams). All nullable, so rows that aren't
 * linked keep them empty.
 */
data class NutritionColumns(
    val offCode: String? = null,
    val offName: String? = null,
    val offBrand: String? = null,
    val energyKcal: Double? = null,
    val fat: Double? = null,
    val saturatedFat: Double? = null,
    val carbohydrates: Double? = null,
    val sugars: Double? = null,
    val fiber: Double? = null,
    val proteins: Double? = null,
    val salt: Double? = null
)
