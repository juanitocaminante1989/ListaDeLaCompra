package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * The shopping list made for a recipe, at most one per recipe. Removing the recipe or the list
 * removes the link, never the other side.
 */
@Entity(
    tableName = "recipe_lists",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("listId")]
)
data class RecipeListEntity(
    @PrimaryKey
    val recipeId: Long,
    val listId: Long
)
