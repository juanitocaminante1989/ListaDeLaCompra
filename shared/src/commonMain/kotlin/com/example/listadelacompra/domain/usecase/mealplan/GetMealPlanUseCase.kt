package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.recipe.endOfWeek
import com.example.listadelacompra.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** The recipes planned for the week starting on [weekStart] (a Monday). */
class GetMealPlanUseCase(
    private val repository: MealPlanRepository
) {
    operator fun invoke(weekStart: LocalDate): Flow<List<MealPlanEntry>> =
        repository.getEntries(weekStart, weekStart.endOfWeek())
}
