package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.repository.MealPlanRepository
import kotlinx.datetime.LocalDate

/** Stops repeating a recipe every week from [from] on; the weeks before keep it. */
class StopRecurringMealUseCase(
    private val repository: MealPlanRepository
) {
    suspend operator fun invoke(recurringId: Long, from: LocalDate) = repository.stopRecurring(recurringId, from)
}
