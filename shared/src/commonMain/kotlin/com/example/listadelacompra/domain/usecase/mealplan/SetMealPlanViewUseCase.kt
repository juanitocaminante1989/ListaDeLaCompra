package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.MealPlanView
import com.example.listadelacompra.domain.repository.RecipeSettingsRepository

/** Saves the view of the diet tab, so it opens with it next time. */
class SetMealPlanViewUseCase(
    private val repository: RecipeSettingsRepository
) {
    suspend operator fun invoke(view: MealPlanView) = repository.setMealPlanView(view)
}
