package com.example.listadelacompra.di

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.MIGRATION_1_2
import com.example.listadelacompra.data.local.MIGRATION_2_3
import com.example.listadelacompra.data.local.MIGRATION_3_4
import com.example.listadelacompra.data.local.MIGRATION_4_5
import com.example.listadelacompra.data.local.MIGRATION_5_6
import com.example.listadelacompra.data.local.MIGRATION_6_7
import com.example.listadelacompra.data.local.MIGRATION_7_8
import com.example.listadelacompra.data.local.MIGRATION_8_9
import com.example.listadelacompra.data.local.MIGRATION_9_10
import com.example.listadelacompra.data.local.MIGRATION_10_11
import com.example.listadelacompra.data.local.MIGRATION_11_12
import com.example.listadelacompra.data.local.MIGRATION_12_13
import com.example.listadelacompra.data.local.MIGRATION_13_14
import com.example.listadelacompra.data.local.MIGRATION_14_15
import com.example.listadelacompra.data.local.MIGRATION_15_16
import com.example.listadelacompra.data.local.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.dsl.module

/** Needs a `RoomDatabase.Builder<AppDatabase>` and the settings `DataStore` from [platformModule]. */
val databaseModule = module {
    single {
        get<RoomDatabase.Builder<AppDatabase>>()
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
    single { get<AppDatabase>().shoppingListDao() }
    single { get<AppDatabase>().shoppingItemDao() }
    single { get<AppDatabase>().categoryDao() }
    single { get<AppDatabase>().supermarketDao() }
    single { get<AppDatabase>().backupDao() }
    single { get<AppDatabase>().recipeDao() }
    single { get<AppDatabase>().mealPlanDao() }
    single { SettingsDataStore(get()) }
}
