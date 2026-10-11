package com.example.listadelacompra.data.local.entity

import com.example.listadelacompra.domain.model.ItemUnit

/** An ingredient of a recipe: [RecipeIngredientEntity] joined with its [ItemEntity]. */
data class RecipeIngredientRow(
    val recipeId: Long,
    val itemId: Long,
    val name: String,
    val quantity: Int,
    val unit: ItemUnit,
    val categoryId: Long?
)
