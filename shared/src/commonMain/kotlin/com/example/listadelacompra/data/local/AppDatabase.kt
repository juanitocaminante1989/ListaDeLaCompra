package com.example.listadelacompra.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import com.example.listadelacompra.data.local.dao.BackupDao
import com.example.listadelacompra.data.local.dao.CategoryDao
import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.local.dao.ShoppingListDao
import com.example.listadelacompra.data.local.dao.SupermarketDao
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity

@Database(
    entities = [
        ShoppingListEntity::class,
        ItemEntity::class,
        ListItemEntity::class,
        CategoryEntity::class,
        SupermarketEntity::class,
        SupermarketItemEntity::class,
        PurchaseEntity::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(Converters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun shoppingItemDao(): ShoppingItemDao
    abstract fun categoryDao(): CategoryDao
    abstract fun supermarketDao(): SupermarketDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val DATABASE_NAME = "lista_de_la_compra.db"
    }
}

// Room generates the actual implementations for every platform.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
