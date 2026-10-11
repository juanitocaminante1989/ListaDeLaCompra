package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.RecurringMeal
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class MealPlanningTest {

    private val monday = LocalDate(2026, 10, 5)
    private val sunday = LocalDate(2026, 10, 11)

    private fun sundayLentils(
        startDate: LocalDate = LocalDate(2026, 9, 1),
        endDate: LocalDate? = null,
        skipped: Set<LocalDate> = emptySet()
    ) = RecurringMeal(
        id = 3,
        dayOfWeek = DayOfWeek.SUNDAY,
        meal = MealType.LUNCH,
        recipeId = 10,
        startDate = startDate,
        endDate = endDate,
        skippedDates = skipped
    )

    @Test
    fun `a recurring meal shows on its day of the week`() {
        val plan = mealPlanBetween(emptyList(), listOf(sundayLentils()), monday, sunday)

        assertEquals(listOf(MealPlanEntry(date = sunday, meal = MealType.LUNCH, recipeId = 10, recurringId = 3)), plan)
    }

    @Test
    fun `it repeats every week in a longer range`() {
        val plan = mealPlanBetween(emptyList(), listOf(sundayLentils()), monday, LocalDate(2026, 10, 25))

        assertEquals(listOf(sunday, LocalDate(2026, 10, 18), LocalDate(2026, 10, 25)), plan.map { it.date })
    }

    @Test
    fun `it doesn't show before it starts, after it ends or on skipped days`() {
        assertEquals(emptyList(), mealPlanBetween(emptyList(), listOf(sundayLentils(startDate = LocalDate(2026, 10, 12))), monday, sunday))
        assertEquals(emptyList(), mealPlanBetween(emptyList(), listOf(sundayLentils(endDate = LocalDate(2026, 10, 10))), monday, sunday))
        assertEquals(emptyList(), mealPlanBetween(emptyList(), listOf(sundayLentils(skipped = setOf(sunday))), monday, sunday))
    }

    @Test
    fun `a day entry for the same meal and recipe isn't repeated`() {
        val dayEntry = MealPlanEntry(id = 1, date = sunday, meal = MealType.LUNCH, recipeId = 10)

        val plan = mealPlanBetween(listOf(dayEntry), listOf(sundayLentils()), monday, sunday)

        assertEquals(listOf(dayEntry), plan)
    }

    @Test
    fun `day entries and recurring meals are merged by date`() {
        val mondayEntry = MealPlanEntry(id = 1, date = monday, meal = MealType.DINNER, recipeId = 11)

        val plan = mealPlanBetween(listOf(mondayEntry), listOf(sundayLentils()), monday, sunday)

        assertEquals(listOf(monday, sunday), plan.map { it.date })
    }
}
