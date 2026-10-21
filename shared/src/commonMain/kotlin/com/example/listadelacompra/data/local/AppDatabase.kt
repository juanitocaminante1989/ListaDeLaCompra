package com.example.listadelacompra.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import com.example.listadelacompra.data.local.dao.BackupDao
import com.example.listadelacompra.data.local.dao.CategoryDao
import com.example.listadelacompra.data.local.dao.MealPlanDao
import com.example.listadelacompra.data.local.dao.RecipeDao
import com.example.listadelacompra.data.local.dao.ShoppingItemDao
import com.example.listadelacompra.data.local.dao.ShoppingListDao
import com.example.listadelacompra.data.local.dao.SupermarketDao
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.local.entity.ItemEntity
import com.example.listadelacompra.data.local.entity.ListItemEntity
import com.example.listadelacompra.data.local.entity.MealPlanEntryEntity
import com.example.listadelacompra.data.local.entity.PurchaseEntity
import com.example.listadelacompra.data.local.entity.RecipeEntity
import com.example.listadelacompra.data.local.entity.RecipeIngredientEntity
import com.example.listadelacompra.data.local.entity.RecipeListEntity
import com.example.listadelacompra.data.local.entity.RecurringMealEntity
import com.example.listadelacompra.data.local.entity.RecurringMealSkipEntity
import com.example.listadelacompra.data.local.entity.ShoppingListEntity
import com.example.listadelacompra.data.local.entity.SupermarketEntity
import com.example.listadelacompra.data.local.entity.SupermarketItemEntity

/**
 * The Room database: every table of the app and the DAO of each area. Schema changes need a new
 * version, a migration in `Migrations.kt` and its registration in `DatabaseModule`.
 */
@Database(
    entities = [
        ShoppingListEntity::class,
        ItemEntity::class,
        ListItemEntity::class,
        CategoryEntity::class,
        SupermarketEntity::class,
        SupermarketItemEntity::class,
        PurchaseEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        RecipeListEntity::class,
        MealPlanEntryEntity::class,
        RecurringMealEntity::class,
        RecurringMealSkipEntity::class
    ],
    version = 14,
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
    abstract fun recipeDao(): RecipeDao
    abstract fun mealPlanDao(): MealPlanDao

    companion object {
        const val DATABASE_NAME = "lista_de_la_compra.db"
    }
}

// Room generates the actual implementations for every platform.
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
