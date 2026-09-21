package com.example.listadelacompra.di

import androidx.room.Room
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.SettingsDataStore
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(get(), AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            // Pre-release app, no installed users to migrate yet: destructive migration
            // is fine until the schema needs a real upgrade path.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
    single { get<AppDatabase>().shoppingListDao() }
    single { get<AppDatabase>().shoppingItemDao() }
    single { SettingsDataStore(get()) }
}
