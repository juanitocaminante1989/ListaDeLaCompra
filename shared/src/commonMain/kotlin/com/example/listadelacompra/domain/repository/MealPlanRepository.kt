package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * The weekly diet: which recipes are planned for which meal of which day, one-off or repeated
 * every week.
 */
interface MealPlanRepository {
    /** The recipes planned from [from] to [to], both included, by date, recurring ones included. */
    fun getEntries(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>>
    /**
     * Plans each of [recipeIds] for the [meal] of [date]; with [repeatWeekly], for that meal of
     * the same day of every week from [date] on. Those already planned there stay once.
     */
    suspend fun addEntries(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean)
    /** Takes [entry] out of its day; a recurring one keeps repeating on the other weeks. */
    suspend fun removeEntry(entry: MealPlanEntry)
    /** The first day the recurring meal [recurringId] is planned, or null if it doesn't exist. */
    suspend fun getRecurringStart(recurringId: Long): LocalDate?
    /** Makes the recurring meal [recurringId] repeat until [lastDate], included. */
    suspend fun endRecurring(recurringId: Long, lastDate: LocalDate)
    /** Deletes the recurring meal [recurringId] from every week. */
    suspend fun deleteRecurring(recurringId: Long)
    /** How many days from [from] on, included, [recipeId] is planned for that day only. */
    suspend fun countEntriesFrom(recipeId: Long, from: LocalDate): Int
    /** Deletes the days from [from] on, included, [recipeId] is planned for that day only. */
    suspend fun deleteEntriesFrom(recipeId: Long, from: LocalDate)
    /** The recurring meals of [recipeId] still repeating on [from] or later. */
    suspend fun getRecurringIdsFrom(recipeId: Long, from: LocalDate): List<Long>
}
