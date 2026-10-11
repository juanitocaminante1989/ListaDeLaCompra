package com.example.listadelacompra.domain.recipe

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.RecurringMeal
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * The diet from [from] to [to]: the [entries] planned for one day plus a day entry for every
 * time a [recurring] meal falls in that range. A recurring meal doesn't repeat what a day entry
 * already plans (same day, meal and recipe). Sorted by date.
 */
fun mealPlanBetween(
    entries: List<MealPlanEntry>,
    recurring: List<RecurringMeal>,
    from: LocalDate,
    to: LocalDate
): List<MealPlanEntry> {
    val planned = entries.mapTo(HashSet()) { Triple(it.date, it.meal, it.recipeId) }
    val days = generateSequence(from) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= to }.toList()
    val occurrences = recurring.flatMap { meal ->
        days
            .filter { day ->
                day.dayOfWeek == meal.dayOfWeek &&
                    day >= meal.startDate &&
                    (meal.endDate == null || day <= meal.endDate) &&
                    day !in meal.skippedDates &&
                    Triple(day, meal.meal, meal.recipeId) !in planned
            }
            .map { day -> MealPlanEntry(date = day, meal = meal.meal, recipeId = meal.recipeId, recurringId = meal.id) }
    }
    return (entries + occurrences).sortedBy { it.date }
}
