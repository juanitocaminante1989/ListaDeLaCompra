package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A supermarket. The items it has are linked through [SupermarketItemEntity]. */
@Entity(tableName = "supermarkets")
data class SupermarketEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String
)
