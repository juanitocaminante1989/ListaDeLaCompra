package com.example.listadelacompra.di

import androidx.room.Room
import com.example.listadelacompra.data.local.AppDatabase
import com.example.listadelacompra.data.local.AppLocaleStore
import com.example.listadelacompra.data.local.IosAppLocaleStore
import com.example.listadelacompra.data.local.SETTINGS_DATASTORE_FILE
import com.example.listadelacompra.data.local.createSettingsDataStore
import com.example.listadelacompra.data.reminder.LocalNotificationReminderScheduler
import com.example.listadelacompra.domain.reminder.ReminderScheduler
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual val platformModule = module {
    single { Room.databaseBuilder<AppDatabase>(name = "${documentDirectory()}/${AppDatabase.DATABASE_NAME}") }
    single { createSettingsDataStore { "${documentDirectory()}/$SETTINGS_DATASTORE_FILE" } }
    single<AppLocaleStore> { IosAppLocaleStore() }
    single<ReminderScheduler> { LocalNotificationReminderScheduler(get(), get(), get(), get(), get()) }
    single { BuildMode(isDebug = isDebugBinary()) }
}

/** True when Xcode built the framework for Debug. */
@OptIn(ExperimentalNativeApi::class)
private fun isDebugBinary(): Boolean = Platform.isDebugBinary

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    return requireNotNull(url?.path) { "Documents directory not available" }
}
