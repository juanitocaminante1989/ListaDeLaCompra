package com.example.listadelacompra.domain.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** The moments of a day a recipe can be planned for, in the order they happen. */
enum class MealType {
    BREAKFAST,
    LUNCH,
    SNACK,
    DINNER
}

/**
 * The recipe [recipeId] is planned for the [meal] of [date]. A day can have several recipes per
 * meal. An entry planned for that day only has its [id]; one that comes from a recipe repeated
 * every week has [recurringId] instead (and [id] 0).
 */
data class MealPlanEntry(
    val id: Long = 0,
    val date: LocalDate,
    val meal: MealType,
    val recipeId: Long,
    val recurringId: Long? = null
) {
    val isRecurring: Boolean get() = recurringId != null
}

/**
 * How much a recipe is planned from a day on: [days] it is planned for that day only, and
 * whether it [repeatsWeekly] then.
 */
data class UpcomingPlan(val days: Int, val repeatsWeekly: Boolean) {
    val isEmpty: Boolean get() = days == 0 && !repeatsWeekly
}

/**
 * The recipe [recipeId] repeated for the [meal] of every [dayOfWeek], from [startDate] to
 * [endDate] (both included; no end while null), except on [skippedDates].
 */
data class RecurringMeal(
    val id: Long = 0,
    val dayOfWeek: DayOfWeek,
    val meal: MealType,
    val recipeId: Long,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val skippedDates: Set<LocalDate> = emptySet()
)

/** How the diet tab shows the plan: the week agenda or the month calendar. */
enum class MealPlanView { WEEK, CALENDAR }
