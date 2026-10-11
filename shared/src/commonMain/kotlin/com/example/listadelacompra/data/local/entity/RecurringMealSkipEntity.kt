package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/** A day (days since 1970-01-01) a recurring meal was taken out of, without stopping it. */
@Entity(
    tableName = "meal_plan_recurring_skips",
    primaryKeys = ["recurringId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = RecurringMealEntity::class,
            parentColumns = ["id"],
            childColumns = ["recurringId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class RecurringMealSkipEntity(
    val recurringId: Long,
    val date: Long
)
