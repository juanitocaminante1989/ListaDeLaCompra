package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.RecipeIngredient

/** Grams an ingredient counts as when its unit says nothing of its weight (units, packs). */
const val ESTIMATED_INGREDIENT_GRAMS = 100.0

/**
 * What one ingredient adds to its recipe: the values of its product scaled to its [grams]
 * ([facts]). [isEstimated] when it is in units or packs and counts as [ESTIMATED_INGREDIENT_GRAMS].
 */
data class IngredientNutrition(
    val ingredient: RecipeIngredient,
    val grams: Double,
    val isEstimated: Boolean,
    val facts: NutritionFacts
)

/**
 * The nutrition values of a whole recipe: [total] adds up its ingredients that have values, each
 * one null when none of them says. [byIngredient] is what each of those ingredients adds, in the
 * recipe's order. [withValues] ingredients count, of which [estimated] are in units or packs and
 * count as [ESTIMATED_INGREDIENT_GRAMS]; [withoutValues] have no product linked and add nothing.
 */
data class RecipeNutrition(
    val total: NutritionFacts,
    val byIngredient: List<IngredientNutrition>,
    val withValues: Int,
    val estimated: Int,
    val withoutValues: Int
)

/**
 * The nutrition values of [ingredients], with [items] by id. Each ingredient uses its item's
 * general product or, without one, the product of one of its supermarkets (the lowest id, so it
 * doesn't change between reads). Values are per 100 g: grams and kilograms scale them by their
 * weight, and units and packs count as [ESTIMATED_INGREDIENT_GRAMS] whatever their quantity.
 */
fun recipeNutrition(ingredients: List<RecipeIngredient>, items: Map<Long, Item>): RecipeNutrition {
    val parts = ingredients.mapNotNull { ingredient ->
        val item = items[ingredient.itemId] ?: return@mapNotNull null
        val product = item.nutrition ?: item.supermarketNutrition.minByOrNull { it.key }?.value
        val facts = product?.nutrition?.takeUnless { it.isEmpty } ?: return@mapNotNull null
        val grams = ingredientGrams(ingredient)
        IngredientNutrition(ingredient, grams, isEstimated = !ingredient.unit.isWeight, facts = facts.scaled(grams / 100.0))
    }
    val scaled = parts.map { it.facts }
    fun sum(value: (NutritionFacts) -> Double?): Double? =
        scaled.mapNotNull(value).takeIf { it.isNotEmpty() }?.sum()
    return RecipeNutrition(
        total = NutritionFacts(
            energyKcal = sum { it.energyKcal },
            fat = sum { it.fat },
            saturatedFat = sum { it.saturatedFat },
            carbohydrates = sum { it.carbohydrates },
            sugars = sum { it.sugars },
            fiber = sum { it.fiber },
            proteins = sum { it.proteins },
            salt = sum { it.salt }
        ),
        byIngredient = parts,
        withValues = parts.size,
        estimated = parts.count { it.isEstimated },
        withoutValues = ingredients.size - parts.size
    )
}

/** The weight of [ingredient] in grams; units and packs count as [ESTIMATED_INGREDIENT_GRAMS]. */
fun ingredientGrams(ingredient: RecipeIngredient): Double = when (ingredient.unit) {
    ItemUnit.GRAMS -> ingredient.quantity.toDouble()
    ItemUnit.KILOGRAMS -> ingredient.quantity * 1000.0
    ItemUnit.UNITS, ItemUnit.PACKS -> ESTIMATED_INGREDIENT_GRAMS
}

private val ItemUnit.isWeight: Boolean
    get() = this == ItemUnit.GRAMS || this == ItemUnit.KILOGRAMS

private fun NutritionFacts.scaled(factor: Double) = NutritionFacts(
    energyKcal = energyKcal?.times(factor),
    fat = fat?.times(factor),
    saturatedFat = saturatedFat?.times(factor),
    carbohydrates = carbohydrates?.times(factor),
    sugars = sugars?.times(factor),
    fiber = fiber?.times(factor),
    proteins = proteins?.times(factor),
    salt = salt?.times(factor)
)
