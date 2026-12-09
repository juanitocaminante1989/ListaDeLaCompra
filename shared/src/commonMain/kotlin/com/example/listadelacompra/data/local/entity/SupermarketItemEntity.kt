package com.example.listadelacompra.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * An item being available in a supermarket, with the Open Food Facts product it is there and what
 * it costs there, and the EasyCompra product it is linked to there, which keeps that price and
 * product up to date while [priceFromStore] and [nutritionFromStore] say they came from it. Removing
 * the supermarket or the item removes the link, never the other side; that product and price go
 * with the link.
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
    val price: PriceColumns? = null,
    /** The EasyCompra product of the item in this supermarket; null (every column empty) when not linked. */
    @Embedded
    val store: StoreLinkColumns? = null,
    /** True while the price came from the linked EasyCompra product, so refreshing it may change it. */
    @ColumnInfo(defaultValue = "0")
    val priceFromStore: Boolean = false,
    /** True while the product (nutrition values) came from the linked EasyCompra product. */
    @ColumnInfo(defaultValue = "0")
    val nutritionFromStore: Boolean = false
)
