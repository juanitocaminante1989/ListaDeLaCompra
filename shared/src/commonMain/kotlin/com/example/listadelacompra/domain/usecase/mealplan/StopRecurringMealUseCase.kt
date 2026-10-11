package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Stops repeating a recipe every week from [from] on; the weeks before keep it. If it hadn't
 * started by then, it is deleted, as nothing of it would be left.
 */
class StopRecurringMealUseCase(
    private val repository: MealPlanRepository,
    private val transaction: TransactionRunner
) {
    suspend operator fun invoke(recurringId: Long, from: LocalDate) = transaction.run {
        repository.stopRecurring(recurringId, from)
    }
}

/** What [StopRecurringMealUseCase] does, for use cases that already run in a transaction. */
internal suspend fun MealPlanRepository.stopRecurring(recurringId: Long, from: LocalDate) {
    val start = getRecurringStart(recurringId) ?: return
    if (from <= start) {
        deleteRecurring(recurringId)
    } else {
        endRecurring(recurringId, from.minus(DatePeriod(days = 1)))
    }
}
