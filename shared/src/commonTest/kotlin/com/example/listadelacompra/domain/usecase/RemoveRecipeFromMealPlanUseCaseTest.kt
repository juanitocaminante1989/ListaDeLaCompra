package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.model.UpcomingPlan
import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.usecase.fakes.DirectTransactionRunner
import com.example.listadelacompra.domain.usecase.mealplan.GetUpcomingPlanUseCase
import com.example.listadelacompra.domain.usecase.mealplan.RemoveRecipeFromMealPlanUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A recurring meal of [recipeId] from [start] to [end] (no end while null). */
private data class Recurring(val recipeId: Long, val start: LocalDate, val end: LocalDate? = null)

/** The diet as days planned once ([entries]) and recurring meals by id ([recurring]). */
private class FakeMealPlan : MealPlanRepository {
    val entries = mutableListOf<MealPlanEntry>()
    val recurring = mutableMapOf<Long, Recurring>()

    override fun getEntries(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>> = emptyFlow()
    override suspend fun addEntries(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean) = Unit
    override suspend fun removeEntry(entry: MealPlanEntry) = Unit
    override suspend fun getRecurringStart(recurringId: Long): LocalDate? = recurring[recurringId]?.start

    override suspend fun endRecurring(recurringId: Long, lastDate: LocalDate) {
        recurring[recurringId] = recurring.getValue(recurringId).copy(end = lastDate)
    }

    override suspend fun deleteRecurring(recurringId: Long) {
        recurring.remove(recurringId)
    }

    override suspend fun countEntriesFrom(recipeId: Long, from: LocalDate): Int =
        entries.count { it.recipeId == recipeId && it.date >= from }

    override suspend fun deleteEntriesFrom(recipeId: Long, from: LocalDate) {
        entries.removeAll { it.recipeId == recipeId && it.date >= from }
    }

    override suspend fun getRecurringIdsFrom(recipeId: Long, from: LocalDate): List<Long> =
        recurring.filterValues { it.recipeId == recipeId && (it.end == null || it.end >= from) }.keys.toList()
}

class RemoveRecipeFromMealPlanUseCaseTest {

    private val today = LocalDate(2026, 10, 12)
    private val plan = FakeMealPlan()

    private fun entry(recipeId: Long, date: LocalDate) = MealPlanEntry(date = date, meal = MealType.LUNCH, recipeId = recipeId)

    @Test
    fun `the upcoming plan counts the days from today on and whether it repeats`() = runTest {
        plan.entries += listOf(entry(1, LocalDate(2026, 10, 11)), entry(1, today), entry(1, LocalDate(2026, 10, 14)), entry(2, today))
        plan.recurring[1] = Recurring(1, start = LocalDate(2026, 9, 1), end = LocalDate(2026, 10, 1))

        assertEquals(UpcomingPlan(days = 2, repeatsWeekly = false), GetUpcomingPlanUseCase(plan)(1, today))

        plan.recurring[2] = Recurring(1, start = LocalDate(2026, 9, 1))

        assertEquals(UpcomingPlan(days = 2, repeatsWeekly = true), GetUpcomingPlanUseCase(plan)(1, today))
    }

    @Test
    fun `a recipe planned only in the past has no upcoming plan`() = runTest {
        plan.entries += entry(1, LocalDate(2026, 10, 11))

        assertTrue(GetUpcomingPlanUseCase(plan)(1, today).isEmpty)
    }

    @Test
    fun `removing it deletes its days from today on and keeps the past and other recipes`() = runTest {
        val yesterday = entry(1, LocalDate(2026, 10, 11))
        val other = entry(2, today)
        plan.entries += listOf(yesterday, entry(1, today), entry(1, LocalDate(2026, 10, 20)), other)

        RemoveRecipeFromMealPlanUseCase(plan, DirectTransactionRunner)(1, from = today)

        assertEquals(listOf(yesterday, other), plan.entries)
    }

    @Test
    fun `removing it stops its recurring meals, deleting those that hadn't started`() = runTest {
        plan.recurring[1] = Recurring(1, start = LocalDate(2026, 9, 1))
        plan.recurring[2] = Recurring(1, start = LocalDate(2026, 10, 15))
        plan.recurring[3] = Recurring(1, start = LocalDate(2026, 8, 1), end = LocalDate(2026, 9, 1))
        plan.recurring[4] = Recurring(2, start = LocalDate(2026, 9, 1))

        RemoveRecipeFromMealPlanUseCase(plan, DirectTransactionRunner)(1, from = today)

        assertEquals(
            mapOf(
                1L to Recurring(1, start = LocalDate(2026, 9, 1), end = LocalDate(2026, 10, 11)),
                3L to Recurring(1, start = LocalDate(2026, 8, 1), end = LocalDate(2026, 9, 1)),
                4L to Recurring(2, start = LocalDate(2026, 9, 1))
            ),
            plan.recurring
        )
    }
}
