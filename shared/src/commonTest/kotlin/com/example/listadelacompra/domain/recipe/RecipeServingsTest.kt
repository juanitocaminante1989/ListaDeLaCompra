package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.ItemUnit
import com.example.listadelacompra.domain.model.MAX_SERVINGS
import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.RecipeIngredient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class RecipeServingsTest {

    @Test
    fun `quantities grow and shrink in proportion to the people`() {
        assertEquals(6.0, scaledQuantity(3, from = 2, to = 4))
        assertEquals(2.25, scaledQuantity(3, from = 4, to = 3))
        assertEquals(0.25, scaledQuantity(1, from = 4, to = 1))
    }

    @Test
    fun `what goes to a list is rounded up and never nothing`() {
        assertEquals(3, quantityToBuy(2.25))
        assertEquals(3, quantityToBuy(3.0))
        assertEquals(3, quantityToBuy(scaledQuantity(1, from = 3, to = 9)))
        assertEquals(1, quantityToBuy(0.25))
    }

    @Test
    fun `people stay between 1 and the most allowed`() {
        assertEquals(1, validServings(0))
        assertEquals(5, validServings(5))
        assertEquals(MAX_SERVINGS, validServings(MAX_SERVINGS + 1))
    }

    @Test
    fun `nutrition values scale with the people, units included`() {
        val ingredient = RecipeIngredient(itemId = 1, name = "Huevo", quantity = 2, unit = ItemUnit.UNITS)
        val part = IngredientNutrition(ingredient, grams = 100.0, isEstimated = true, facts = NutritionFacts(energyKcal = 150.0, fat = 10.0))
        val nutrition = RecipeNutrition(
            total = part.facts,
            byIngredient = listOf(part),
            withValues = 1,
            estimated = 1,
            withoutValues = 0
        )

        val forSix = nutrition.forServings(from = 2, to = 6)

        assertEquals(450.0, forSix.total.energyKcal)
        assertEquals(30.0, forSix.total.fat)
        assertNull(forSix.total.proteins)
        assertEquals(300.0, forSix.byIngredient.single().grams)
        assertEquals(450.0, forSix.byIngredient.single().facts.energyKcal)
        assertSame(nutrition, nutrition.forServings(from = 2, to = 2))
    }
}
