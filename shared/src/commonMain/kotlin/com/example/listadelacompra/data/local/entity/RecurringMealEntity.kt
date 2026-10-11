package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.listadelacompra.domain.model.MealType

/**
 * A recipe planned for a meal of the same day of every week, from [startDate] to [endDate]
 * (both included; no end while null), as days since 1970-01-01. Deleting the recipe removes it.
 */
@Entity(
    tableName = "meal_plan_recurring",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recipeId")]
)
data class RecurringMealEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** ISO day of the week: 1 is Monday, 7 is Sunday. */
    val dayOfWeek: Int,
    val meal: MealType,
    val recipeId: Long,
    val startDate: Long,
    val endDate: Long? = null
)
