package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.Item
import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.NutritionProduct
import com.example.listadelacompra.domain.model.RecipeIngredient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RecipeNutritionTest {

    private fun product(facts: NutritionFacts) = NutritionProduct(code = "1", name = "", nutrition = facts)

    private fun item(id: Long, facts: NutritionFacts? = null, bySupermarket: Map<Long, NutritionFacts> = emptyMap()) =
        Item(
            id = id,
            name = "",
            nutrition = facts?.let(::product),
            supermarketNutrition = bySupermarket.mapValues { product(it.value) }
        )

    private fun ingredient(itemId: Long, quantity: Int, unit: ItemUnit) =
        RecipeIngredient(itemId = itemId, name = "", quantity = quantity, unit = unit)

    @Test
    fun `grams and kilograms scale the values per 100 g`() {
        val items = mapOf(
            1L to item(1, NutritionFacts(energyKcal = 350.0, proteins = 20.0)),
            2L to item(2, NutritionFacts(energyKcal = 40.0, proteins = 1.0))
        )

        val result = recipeNutrition(
            listOf(ingredient(1, 250, ItemUnit.GRAMS), ingredient(2, 1, ItemUnit.KILOGRAMS)),
            items
        )

        assertEquals(875.0 + 400.0, result.total.energyKcal)
        assertEquals(50.0 + 10.0, result.total.proteins)
        assertEquals(2, result.withValues)
        assertEquals(0, result.estimated)
    }

    @Test
    fun `units and packs count as 100 g whatever their quantity`() {
        val items = mapOf(
            1L to item(1, NutritionFacts(fat = 10.0)),
            2L to item(2, NutritionFacts(fat = 5.0))
        )

        val result = recipeNutrition(listOf(ingredient(1, 6, ItemUnit.UNITS), ingredient(2, 3, ItemUnit.PACKS)), items)

        assertEquals(15.0, result.total.fat)
        assertEquals(2, result.estimated)
    }

    @Test
    fun `a supermarket product is used when there is no general one`() {
        val items = mapOf(
            1L to item(1, bySupermarket = mapOf(7L to NutritionFacts(sugars = 9.0), 3L to NutritionFacts(sugars = 4.0))),
            2L to item(2, NutritionFacts(sugars = 1.0), bySupermarket = mapOf(3L to NutritionFacts(sugars = 50.0)))
        )

        val result = recipeNutrition(listOf(ingredient(1, 100, ItemUnit.GRAMS), ingredient(2, 100, ItemUnit.GRAMS)), items)

        assertEquals(4.0 + 1.0, result.total.sugars)
    }

    @Test
    fun `ingredients without values add nothing and are counted apart`() {
        val items = mapOf(
            1L to item(1, NutritionFacts(salt = 2.0)),
            2L to item(2),
            3L to item(3, NutritionFacts())
        )

        val result = recipeNutrition(
            listOf(ingredient(1, 200, ItemUnit.GRAMS), ingredient(2, 1, ItemUnit.UNITS), ingredient(3, 1, ItemUnit.UNITS)),
            items
        )

        assertEquals(4.0, result.total.salt)
        assertNull(result.total.fiber)
        assertEquals(1, result.withValues)
        assertEquals(2, result.withoutValues)
    }

    @Test
    fun `each ingredient with values tells what it adds, in the recipe's order`() {
        val items = mapOf(
            1L to item(1, NutritionFacts(proteins = 12.0)),
            2L to item(2),
            3L to item(3, NutritionFacts(proteins = 8.0))
        )

        val result = recipeNutrition(
            listOf(ingredient(1, 2, ItemUnit.UNITS), ingredient(2, 100, ItemUnit.GRAMS), ingredient(3, 1, ItemUnit.KILOGRAMS)),
            items
        )

        assertEquals(listOf(1L, 3L), result.byIngredient.map { it.ingredient.itemId })
        assertEquals(listOf(100.0, 1000.0), result.byIngredient.map { it.grams })
        assertEquals(listOf(true, false), result.byIngredient.map { it.isEstimated })
        assertEquals(listOf(12.0, 80.0), result.byIngredient.map { it.facts.proteins })
    }
}
