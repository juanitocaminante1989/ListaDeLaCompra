package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.UpcomingPlan
import com.example.listadelacompra.domain.repository.MealPlanRepository
import kotlinx.datetime.LocalDate

/** How much the recipe [recipeId] is planned from [from] on, included. */
class GetUpcomingPlanUseCase(
    private val repository: MealPlanRepository
) {
    suspend operator fun invoke(recipeId: Long, from: LocalDate): UpcomingPlan = UpcomingPlan(
        days = repository.countEntriesFrom(recipeId, from),
        repeatsWeekly = repository.getRecurringIdsFrom(recipeId, from).isNotEmpty()
    )
}
