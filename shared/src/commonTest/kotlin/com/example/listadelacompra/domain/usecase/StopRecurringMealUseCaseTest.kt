package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.mealplan.StopRecurringMealUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Recurring meals by id: when each starts, and the last day of those that were stopped. */
private class FakeRecurringMeals(vararg starts: Pair<Long, LocalDate>) : MealPlanRepository {
    val starts = starts.toMap().toMutableMap()
    val ends = mutableMapOf<Long, LocalDate>()

    override fun getEntries(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>> = emptyFlow()
    override suspend fun addEntries(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean) = Unit
    override suspend fun removeEntry(entry: MealPlanEntry) = Unit
    override suspend fun getRecurringStart(recurringId: Long): LocalDate? = starts[recurringId]

    override suspend fun endRecurring(recurringId: Long, lastDate: LocalDate) {
        ends[recurringId] = lastDate
    }

    override suspend fun deleteRecurring(recurringId: Long) {
        starts.remove(recurringId)
    }

    override suspend fun countEntriesFrom(recipeId: Long, from: LocalDate): Int = 0
    override suspend fun deleteEntriesFrom(recipeId: Long, from: LocalDate) = Unit
    override suspend fun getRecurringIdsFrom(recipeId: Long, from: LocalDate): List<Long> = emptyList()
}

class StopRecurringMealUseCaseTest {

    private val monday = LocalDate(2026, 10, 5)

    @Test
    fun `stopping it after it started keeps it until the day before`() = runTest {
        val meals = FakeRecurringMeals(1L to monday)

        StopRecurringMealUseCase(meals, DirectTransactionRunner)(1L, from = LocalDate(2026, 10, 12))

        assertEquals(monday, meals.starts[1L])
        assertEquals(LocalDate(2026, 10, 11), meals.ends[1L])
    }

    @Test
    fun `stopping it from its first day on deletes it`() = runTest {
        val meals = FakeRecurringMeals(1L to monday)

        StopRecurringMealUseCase(meals, DirectTransactionRunner)(1L, from = monday)

        assertTrue(meals.starts.isEmpty())
        assertTrue(meals.ends.isEmpty())
    }

    @Test
    fun `stopping one that doesn't exist does nothing`() = runTest {
        val meals = FakeRecurringMeals()

        StopRecurringMealUseCase(meals, DirectTransactionRunner)(1L, from = monday)

        assertTrue(meals.ends.isEmpty())
    }
}
