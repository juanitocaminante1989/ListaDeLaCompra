package com.example.listadelacompra.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * An item being available in a supermarket.
 * Removing the supermarket or the item removes the link, never the other side.
 */
@Entity(
    tableName = "supermarket_items",
    primaryKeys = ["supermarketId", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = SupermarketEntity::class,
            parentColumns = ["id"],
            childColumns = ["supermarketId"],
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
data class SupermarketItemEntity(
    val supermarketId: Long,
    val itemId: Long
)
