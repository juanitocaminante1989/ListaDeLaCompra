package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.MAX_SERVINGS
import com.example.listadelacompra.domain.model.NutritionFacts
import kotlin.math.ceil

/** [servings] kept between 1 and [MAX_SERVINGS]. */
fun validServings(servings: Int): Int = servings.coerceIn(1, MAX_SERVINGS)

/** [quantity] of a recipe written for [from] people, for [to] people. */
fun scaledQuantity(quantity: Int, from: Int, to: Int): Double = quantity * to.toDouble() / from

/**
 * What [quantity] comes to in a shopping list, which only holds whole quantities: rounded up, and
 * never less than 1.
 */
fun quantityToBuy(quantity: Double): Int =
    // The small margin keeps results like 3.0000000001 from rounding up to 4.
    ceil(quantity - 1e-9).toInt().coerceAtLeast(1)

/**
 * These values for [to] people of a recipe written for [from]: every value, the total and each
 * ingredient's, grows or shrinks in proportion, units and packs included.
 */
fun RecipeNutrition.forServings(from: Int, to: Int): RecipeNutrition {
    if (from == to) return this
    val factor = to.toDouble() / from
    return copy(
        total = total.scaled(factor),
        byIngredient = byIngredient.map { it.copy(grams = it.grams * factor, facts = it.facts.scaled(factor)) }
    )
}

internal fun NutritionFacts.scaled(factor: Double) = NutritionFacts(
    energyKcal = energyKcal?.times(factor),
    fat = fat?.times(factor),
    saturatedFat = saturatedFat?.times(factor),
    carbohydrates = carbohydrates?.times(factor),
    sugars = sugars?.times(factor),
    fiber = fiber?.times(factor),
    proteins = proteins?.times(factor),
    salt = salt?.times(factor)
)
