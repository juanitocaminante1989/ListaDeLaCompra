package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.listadelacompra.domain.model.MealType

/**
 * A recipe planned for a meal of a day in the weekly diet. Deleting the recipe removes it from
 * the diet. The same recipe can be planned once per meal of a day.
 */
@Entity(
    tableName = "meal_plan",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("recipeId"),
        Index(value = ["date", "meal", "recipeId"], unique = true)
    ]
)
data class MealPlanEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** The day, as days since 1970-01-01. */
    val date: Long,
    val meal: MealType,
    val recipeId: Long
)
