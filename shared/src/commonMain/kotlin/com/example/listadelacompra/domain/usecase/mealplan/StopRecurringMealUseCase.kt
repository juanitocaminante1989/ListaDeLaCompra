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
        val start = repository.getRecurringStart(recurringId) ?: return@run
        if (from <= start) {
            repository.deleteRecurring(recurringId)
        } else {
            repository.endRecurring(recurringId, from.minus(DatePeriod(days = 1)))
        }
    }
}
