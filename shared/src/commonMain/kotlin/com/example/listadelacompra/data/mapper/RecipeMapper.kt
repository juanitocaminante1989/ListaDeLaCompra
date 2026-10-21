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

/**
 * The recipe this row stands for, with its [ingredients] and the [listId] of the shopping list
 * made for it (if any).
 */
fun RecipeEntity.toDomain(ingredients: List<RecipeIngredient>, listId: Long? = null): Recipe = Recipe(
    id = id,
    name = name,
    instructions = instructions,
    prepMinutes = prepMinutes,
    servings = servings,
    ingredients = ingredients,
    listId = listId
)

/** The ingredient this query row stands for. */
fun RecipeIngredientRow.toDomain(): RecipeIngredient = RecipeIngredient(
    itemId = itemId,
    name = name,
    quantity = quantity,
    unit = unit,
    categoryId = categoryId
)

/** The planned meal this row stands for. */
fun MealPlanEntryEntity.toDomain(): MealPlanEntry = MealPlanEntry(
    id = id,
    date = LocalDate.fromEpochDays(date),
    meal = meal,
    recipeId = recipeId
)

/** The row that stores this planned meal; recurring entries are not stored here. */
fun MealPlanEntry.toEntity(): MealPlanEntryEntity = MealPlanEntryEntity(
    id = id,
    date = date.toEpochDays(),
    meal = meal,
    recipeId = recipeId
)

/** The recurring meal this row stands for, with the days it is [skippedDates]. */
fun RecurringMealEntity.toDomain(skippedDates: Set<LocalDate>): RecurringMeal = RecurringMeal(
    id = id,
    dayOfWeek = DayOfWeek(dayOfWeek),
    meal = meal,
    recipeId = recipeId,
    startDate = LocalDate.fromEpochDays(startDate),
    endDate = endDate?.let { LocalDate.fromEpochDays(it) },
    skippedDates = skippedDates
)
