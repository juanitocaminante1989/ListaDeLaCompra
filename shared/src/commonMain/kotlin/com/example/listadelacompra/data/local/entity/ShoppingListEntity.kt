package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A shopping list. Its items are linked through [ListItemEntity]. */
@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Long
)
