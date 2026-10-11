package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.repository.MealPlanRepository
import com.example.listadelacompra.domain.repository.TransactionRunner
import kotlinx.datetime.LocalDate

/**
 * Takes the recipe [recipeId] out of the diet from [from] on, included: the days it was planned
 * for are deleted and it stops repeating every week. The days before are kept.
 */
class RemoveRecipeFromMealPlanUseCase(
    private val repository: MealPlanRepository,
    private val transaction: TransactionRunner
) {
    suspend operator fun invoke(recipeId: Long, from: LocalDate) = transaction.run {
        repository.deleteEntriesFrom(recipeId, from)
        repository.getRecurringIdsFrom(recipeId, from).forEach { repository.stopRecurring(it, from) }
    }
}
