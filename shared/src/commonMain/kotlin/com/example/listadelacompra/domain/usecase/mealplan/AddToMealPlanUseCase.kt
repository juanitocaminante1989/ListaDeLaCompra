package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.MealType
import com.example.listadelacompra.domain.repository.MealPlanRepository
import kotlinx.datetime.LocalDate

class AddToMealPlanUseCase(
    private val repository: MealPlanRepository
) {
    /** With [repeatWeekly], the recipes are planned for that meal of the same day of every week from [date] on. */
    suspend operator fun invoke(date: LocalDate, meal: MealType, recipeIds: Collection<Long>, repeatWeekly: Boolean = false) {
        if (recipeIds.isNotEmpty()) repository.addEntries(date, meal, recipeIds, repeatWeekly)
    }
}
