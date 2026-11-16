package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.repository.MealPlanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** The recipes planned from [from] to [to], both included, with the weekly repetitions expanded. */
class GetMealPlanBetweenUseCase(
    private val repository: MealPlanRepository
) {
    operator fun invoke(from: LocalDate, to: LocalDate): Flow<List<MealPlanEntry>> =
        repository.getEntries(from, to)
}
