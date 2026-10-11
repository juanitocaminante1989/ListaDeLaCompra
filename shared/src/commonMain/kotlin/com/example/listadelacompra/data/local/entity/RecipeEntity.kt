package com.example.listadelacompra.data.local.entity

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
    /** When the recipe was created, in epoch milliseconds. */
    val createdAt: Long
)
