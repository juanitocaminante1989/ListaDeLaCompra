package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.repository.MealPlanRepository

/** Takes one planned meal out of its day only; a recurring one keeps repeating on the other weeks. */
class RemoveFromMealPlanUseCase(
    private val repository: MealPlanRepository
) {
    /** Takes [entry] out of its day only; a recurring one keeps repeating on the other weeks. */
    suspend operator fun invoke(entry: MealPlanEntry) = repository.removeEntry(entry)
}
