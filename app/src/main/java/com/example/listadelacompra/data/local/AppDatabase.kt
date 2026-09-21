package com.example.listadelacompra.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.local.dao.ShoppingListDao
import com.example.listadelacompra.data.local.entity.ShoppingItemEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity

@Database(
    entities = [ShoppingListEntity::class, ShoppingItemEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun shoppingItemDao(): ShoppingItemDao

    companion object {
        const val DATABASE_NAME = "lista_de_la_compra.db"
    }
}
