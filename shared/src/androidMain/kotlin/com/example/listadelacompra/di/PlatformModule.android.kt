package com.example.listadelacompra.di

import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.listadelacompra.data.local.AndroidAppLocaleStore
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.AppLocaleStore
import com.example.listadelacompra.data.local.createSettingsDataStore
import com.example.listadelacompra.data.reminder.WorkManagerReminderScheduler
import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.presentation.notification.ReminderNotifier
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

actual val platformModule = module {
    single {
        val context = androidContext()
        Room.databaseBuilder<AppDatabase>(
            context = context,
            name = context.getDatabasePath(AppDatabase.DATABASE_NAME).absolutePath
        )
    }
    // Same file the former `preferencesDataStore(name = "settings")` delegate used, so saved settings survive.
    single { createSettingsDataStore { androidContext().preferencesDataStoreFile("settings").absolutePath } }
    single<AppLocaleStore> { AndroidAppLocaleStore() }
    single<ReminderScheduler> { WorkManagerReminderScheduler(androidContext()) }
    single { ReminderNotifier(androidContext()) }
}
