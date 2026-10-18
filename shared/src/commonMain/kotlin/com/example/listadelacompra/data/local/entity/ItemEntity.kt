package com.example.listadelacompra.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.listadelacompra.domain.model.ItemUnit

/** An item on its own, independent of any list. Lists reference it through [ListItemEntity]. */
@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId")]
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val unit: ItemUnit = ItemUnit.UNITS,
    val categoryId: Long? = null,
    /** When the item was created, in epoch milliseconds. */
    val createdAt: Long,
    /**
     * The Open Food Facts product it is linked to, whatever the supermarket; null (every column
     * empty) when not linked. Each supermarket can have its own, in [SupermarketItemEntity].
     */
    @Embedded
    val nutrition: NutritionColumns? = null
)

