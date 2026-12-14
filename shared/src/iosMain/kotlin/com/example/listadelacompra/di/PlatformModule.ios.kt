package com.example.listadelacompra.di

import androidx.room.Room
import com.example.listadelacompra.data.ai.DeviceMemory
import com.example.listadelacompra.data.ai.ModelDirectory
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
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

actual val platformModule = module {
    single { Room.databaseBuilder<AppDatabase>(name = "${documentDirectory()}/${AppDatabase.DATABASE_NAME}") }
    single { createSettingsDataStore { "${documentDirectory()}/$SETTINGS_DATASTORE_FILE" } }
    single<AppLocaleStore> { IosAppLocaleStore() }
    single<ReminderScheduler> { LocalNotificationReminderScheduler(get(), get(), get(), get(), get()) }
    single { BuildMode(isDebug = isDebugBinary()) }
    single { ModelDirectory(modelDirectory()) }
    single { DeviceMemory(NSProcessInfo.processInfo.physicalMemory.toLong()) }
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

/**
 * Where the recipe model is kept: Application Support (not visible in Files), left out of iCloud
 * backups since the model is over a gigabyte and can be downloaded again.
 */
@OptIn(ExperimentalForeignApi::class)
private fun modelDirectory(): String {
    val support = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null
    )
    val folder = requireNotNull(support?.URLByAppendingPathComponent("models")) { "Application Support not available" }
    NSFileManager.defaultManager.createDirectoryAtURL(folder, withIntermediateDirectories = true, attributes = null, error = null)
    folder.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
    return requireNotNull(folder.path) { "Model directory not available" }
}
