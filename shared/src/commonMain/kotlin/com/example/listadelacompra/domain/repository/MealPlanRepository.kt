package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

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
    /** Stops repeating the recurring meal [recurringId] from [from] on; earlier weeks keep it. */
    suspend fun stopRecurring(recurringId: Long, from: LocalDate)
}
