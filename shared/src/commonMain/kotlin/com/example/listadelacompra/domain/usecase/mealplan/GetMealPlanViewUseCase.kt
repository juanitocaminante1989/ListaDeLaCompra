package com.example.listadelacompra.domain.usecase.mealplan

import com.example.listadelacompra.domain.model.MealPlanView
import com.example.listadelacompra.domain.repository.RecipeSettingsRepository
import kotlinx.coroutines.flow.Flow

/** The view the diet tab opens with: the last one the user chose, the week agenda by default. */
class GetMealPlanViewUseCase(
    private val repository: RecipeSettingsRepository
) {
    operator fun invoke(): Flow<MealPlanView> = repository.getMealPlanView()
}
