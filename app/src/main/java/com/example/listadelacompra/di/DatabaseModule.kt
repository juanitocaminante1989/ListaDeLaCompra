package com.example.listadelacompra.di

import androidx.room.Room
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.MIGRATION_1_2
import com.example.listadelacompra.data.local.MIGRATION_2_3
import com.example.listadelacompra.data.local.MIGRATION_3_4
import com.example.listadelacompra.data.local.SettingsDataStore
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(get(), AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
    }
    single { get<AppDatabase>().shoppingListDao() }
    single { get<AppDatabase>().shoppingItemDao() }
    single { get<AppDatabase>().categoryDao() }
    single { SettingsDataStore(get()) }
}
