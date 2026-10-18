package com.example.listadelacompra.domain.model

/**
 * Nutrition values per 100 g (or 100 ml for drinks), as Open Food Facts gives them. Energy is in
 * kcal and the rest in grams; each one is null when the product doesn't say.
 */
data class NutritionFacts(
    val energyKcal: Double? = null,
    val fat: Double? = null,
    val saturatedFat: Double? = null,
    val carbohydrates: Double? = null,
    val sugars: Double? = null,
    val fiber: Double? = null,
    val proteins: Double? = null,
    val salt: Double? = null
) {
    /** True when no value is known, so there is nothing to show. */
    val isEmpty: Boolean
        get() = listOf(energyKcal, fat, saturatedFat, carbohydrates, sugars, fiber, proteins, salt).all { it == null }
}

/**
 * A product of Open Food Facts. [code] is its barcode, which identifies it there; [brand] is null
 * when unknown. [stores] are the shops Open Food Facts says sell it, as its users wrote them (often
 * none); they only come with search results and aren't kept.
 */
data class NutritionProduct(
    val code: String,
    val name: String,
    val brand: String? = null,
    val nutrition: NutritionFacts = NutritionFacts(),
    val stores: List<String> = emptyList()
)
