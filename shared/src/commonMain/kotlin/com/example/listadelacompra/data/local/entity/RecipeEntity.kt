package com.example.listadelacompra.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A recipe. The items it needs are linked through [RecipeIngredientEntity]. */
@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val instructions: String,
    /** Estimated preparation time in minutes, or null if not given. */
    val prepMinutes: Int?,
    /** How many people the ingredients' quantities are for. */
    @ColumnInfo(defaultValue = "2")
    val servings: Int,
    /** When the recipe was created, in epoch milliseconds. */
    val createdAt: Long
)
