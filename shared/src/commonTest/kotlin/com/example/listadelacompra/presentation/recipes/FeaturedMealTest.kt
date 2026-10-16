package com.example.listadelacompra.presentation.recipes

import com.example.listadelacompra.domain.model.MealType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FeaturedMealTest {

    private val plannedToday = mapOf(MealType.BREAKFAST to 1L, MealType.LUNCH to 2L, MealType.DINNER to 3L)

    @Test
    fun `the next planned meal from the upcoming one is featured`() {
        assertEquals(MealType.BREAKFAST, featuredMeal(plannedToday, hour = 8))
        assertEquals(MealType.LUNCH, featuredMeal(plannedToday, hour = 13))
        // Nothing planned for the snack, so dinner comes next.
        assertEquals(MealType.DINNER, featuredMeal(plannedToday, hour = 17))
    }

    @Test
    fun `once every planned meal is past the last one stays featured`() {
        assertEquals(MealType.LUNCH, featuredMeal(mapOf(MealType.BREAKFAST to 1L, MealType.LUNCH to 2L), hour = 22))
    }

    @Test
    fun `nothing is featured on a day without recipes`() {
        assertNull(featuredMeal(emptyMap(), hour = 12))
    }
}
