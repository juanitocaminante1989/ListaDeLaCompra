package com.example.listadelacompra.di

import android.app.ActivityManager
import android.content.pm.ApplicationInfo
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.listadelacompra.data.ai.DeviceMemory
import com.example.listadelacompra.data.ai.ModelDirectory
import com.example.listadelacompra.data.local.AndroidAppLocaleStore
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.AppLocaleStore
import com.example.listadelacompra.data.local.createSettingsDataStore
import com.example.listadelacompra.data.reminder.WorkManagerReminderScheduler
import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.presentation.notification.ReminderNotifier
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import java.io.File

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
    // Set by the build type: debuggable in Debug, not in Release.
    single { BuildMode(isDebug = androidContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) }
    // Outside Auto Backup: the recipe model is over a gigabyte and can be downloaded again.
    single { ModelDirectory(File(androidContext().noBackupFilesDir, "models").absolutePath) }
    // Total memory as the system reports it (a bit under the phone's nominal figure).
    single {
        val memory = ActivityManager.MemoryInfo()
        androidContext().getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        DeviceMemory(memory.totalMem)
    }
}
