package com.example.listadelacompra.data.mapper

import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientRow
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.domain.model.MealPlanEntry
import com.example.listadelacompra.domain.model.Recipe
import com.example.listadelacompra.domain.model.RecipeIngredient
import com.example.listadelacompra.domain.model.RecurringMeal
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

fun RecipeEntity.toDomain(ingredients: List<RecipeIngredient>, listId: Long? = null): Recipe = Recipe(
    id = id,
    name = name,
    instructions = instructions,
    prepMinutes = prepMinutes,
    ingredients = ingredients,
    listId = listId
)

fun RecipeIngredientRow.toDomain(): RecipeIngredient = RecipeIngredient(
    itemId = itemId,
    name = name,
    quantity = quantity,
    unit = unit,
    categoryId = categoryId
)

fun MealPlanEntryEntity.toDomain(): MealPlanEntry = MealPlanEntry(
    id = id,
    date = LocalDate.fromEpochDays(date),
    meal = meal,
    recipeId = recipeId
)

fun MealPlanEntry.toEntity(): MealPlanEntryEntity = MealPlanEntryEntity(
    id = id,
    date = date.toEpochDays(),
    meal = meal,
    recipeId = recipeId
)

fun RecurringMealEntity.toDomain(skippedDates: Set<LocalDate>): RecurringMeal = RecurringMeal(
    id = id,
    dayOfWeek = DayOfWeek(dayOfWeek),
    meal = meal,
    recipeId = recipeId,
    startDate = LocalDate.fromEpochDays(startDate),
    endDate = endDate?.let { LocalDate.fromEpochDays(it) },
    skippedDates = skippedDates
)
