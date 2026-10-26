package com.example.listadelacompra.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * An item being available in a supermarket, with the Open Food Facts product it is there and what
 * it costs there. Removing the supermarket or the item removes the link, never the other side; that
 * product and price go with the link.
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
    val itemId: Long,
    /** The item's product in this supermarket; null (every column empty) when not linked. */
    @Embedded
    val nutrition: NutritionColumns? = null,
    /** What the item costs in this supermarket; null (every column empty) when it has no price. */
    @Embedded
    val price: PriceColumns? = null
)
