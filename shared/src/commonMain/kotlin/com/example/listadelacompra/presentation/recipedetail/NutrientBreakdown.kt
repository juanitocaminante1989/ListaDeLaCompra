package com.example.listadelacompra.presentation.recipedetail

import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.recipe.IngredientNutrition

/** A value of the nutrition facts that a recipe can be broken down by. */
enum class Nutrient(val of: (NutritionFacts) -> Double?) {
    ENERGY({ it.energyKcal }),
    FAT({ it.fat }),
    SATURATED_FAT({ it.saturatedFat }),
    CARBOHYDRATES({ it.carbohydrates }),
    SUGARS({ it.sugars }),
    PROTEINS({ it.proteins }),
    FIBER({ it.fiber }),
    SALT({ it.salt })
}

/**
 * A slice of a nutrient split by ingredient: one ingredient, or several folded together as
 * "others" ([colorSlot] null). [colorSlot] is the place of its color in a categorical palette.
 */
data class BreakdownSlice(
    val ingredients: List<IngredientNutrition>,
    val value: Double,
    val colorSlot: Int?
)

/**
 * What each of [parts] adds of [nutrient], biggest first; those that add nothing are left out.
 * For bars, every ingredient gets its own entry and no color slot.
 */
fun nutrientBars(parts: List<IngredientNutrition>, nutrient: Nutrient): List<BreakdownSlice> =
    parts.mapNotNull { part -> nutrient.of(part.facts)?.takeIf { it > 0 }?.let { BreakdownSlice(listOf(part), it, null) } }
        .sortedByDescending { it.value }

/**
 * [nutrient] split among [parts] for a pie with at most [maxSlices] slices, in the recipe's order.
 * With [maxSlices] ingredients or fewer, each one keeps its place in the recipe as color slot, so it
 * keeps its color whatever the nutrient. With more, the biggest [maxSlices] - 1 get a slot each, in
 * the recipe's order, and the rest are folded into one "others" slice at the end. Ingredients that
 * add nothing of [nutrient] take no slice.
 */
fun nutrientSlices(parts: List<IngredientNutrition>, nutrient: Nutrient, maxSlices: Int = 8): List<BreakdownSlice> {
    val values = parts.mapIndexedNotNull { index, part ->
        nutrient.of(part.facts)?.takeIf { it > 0 }?.let { Triple(index, part, it) }
    }
    if (parts.size <= maxSlices) return values.map { (index, part, value) -> BreakdownSlice(listOf(part), value, index) }
    if (values.size <= maxSlices) {
        return values.mapIndexed { slot, (_, part, value) -> BreakdownSlice(listOf(part), value, slot) }
    }
    val kept = values.sortedByDescending { it.third }.take(maxSlices - 1).map { it.first }.toSet()
    val own = values.filter { it.first in kept }
        .mapIndexed { slot, (_, part, value) -> BreakdownSlice(listOf(part), value, slot) }
    val rest = values.filter { it.first !in kept }
    return own + BreakdownSlice(rest.map { it.second }, rest.sumOf { it.third }, null)
}
