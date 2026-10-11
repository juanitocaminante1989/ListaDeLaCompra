package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * An item a recipe needs, with how much of it ([quantity], in the item's unit).
 * Removing the recipe or the item removes the ingredient, never the other side.
 */
@Entity(
    tableName = "recipe_ingredients",
    primaryKeys = ["recipeId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("itemId")]
)
data class RecipeIngredientEntity(
    val recipeId: Long,
    val itemId: Long,
    val quantity: Int
)
