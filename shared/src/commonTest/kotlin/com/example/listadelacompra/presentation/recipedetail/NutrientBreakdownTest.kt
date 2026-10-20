package com.example.listadelacompra.presentation.recipedetail

import com.example.listadelacompra.domain.model.NutritionFacts
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.recipe.IngredientNutrition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NutrientBreakdownTest {

    private fun part(itemId: Long, fat: Double?) = IngredientNutrition(
        ingredient = RecipeIngredient(itemId = itemId, name = "", quantity = 100),
        grams = 100.0,
        isEstimated = false,
        facts = NutritionFacts(fat = fat, proteins = 1.0)
    )

    private fun ids(slice: BreakdownSlice) = slice.ingredients.map { it.ingredient.itemId }

    @Test
    fun `bars go biggest first and leave out what adds nothing`() {
        val bars = nutrientBars(listOf(part(1, 2.0), part(2, null), part(3, 9.0), part(4, 0.0)), Nutrient.FAT)

        assertEquals(listOf(listOf(3L), listOf(1L)), bars.map(::ids))
    }

    @Test
    fun `with few ingredients each keeps its place in the recipe as color`() {
        val slices = nutrientSlices(listOf(part(1, 2.0), part(2, null), part(3, 9.0)), Nutrient.FAT)

        assertEquals(listOf(listOf(1L), listOf(3L)), slices.map(::ids))
        assertEquals(listOf(0, 2), slices.map { it.colorSlot })
    }

    @Test
    fun `with many ingredients the smallest are folded into others`() {
        val parts = (1L..5L).map { part(it, it.toDouble()) }

        val slices = nutrientSlices(parts, Nutrient.FAT, maxSlices = 3)

        assertEquals(listOf(listOf(4L), listOf(5L), listOf(1L, 2L, 3L)), slices.map(::ids))
        assertEquals(listOf(0, 1, null), slices.map { it.colorSlot })
        assertEquals(6.0, slices.last().value)
    }

    @Test
    fun `nothing is folded when few of many ingredients add the nutrient`() {
        val parts = listOf(part(1, null), part(2, 3.0), part(3, null), part(4, 1.0))

        val slices = nutrientSlices(parts, Nutrient.FAT, maxSlices = 3)

        assertEquals(listOf(listOf(2L), listOf(4L)), slices.map(::ids))
        assertNull(slices.firstOrNull { it.colorSlot == null })
    }
}
