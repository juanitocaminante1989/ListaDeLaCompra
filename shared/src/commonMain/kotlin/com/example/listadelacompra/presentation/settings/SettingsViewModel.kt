package com.example.listadelacompra.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.domain.usecase.backup.ExportDataUseCase
import com.example.listadelacompra.domain.usecase.backup.ExportDatabaseUseCase
import com.example.listadelacompra.domain.usecase.backup.ImportDataUseCase
import com.example.listadelacompra.domain.usecase.backup.ImportDatabaseUseCase
import com.example.listadelacompra.domain.usecase.reminder.GetNotificationSettingsUseCase
import com.example.listadelacompra.domain.usecase.reminder.NotifyAllItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.ObserveMutedReminderItemsUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetNotificationPurchaseCountUseCase
import com.example.listadelacompra.domain.usecase.reminder.SetNotificationsEnabledUseCase
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemePaletteUseCase
import com.example.listadelacompra.domain.usecase.settings.SetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.SetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetThemePaletteUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** State and actions of the settings screen, including the JSON and SQLite exports and imports. */
class SettingsViewModel(
    getThemeMode: GetThemeModeUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    getThemePalette: GetThemePaletteUseCase,
    private val setThemePalette: SetThemePaletteUseCase,
    private val getLanguage: GetLanguageUseCase,
    private val setLanguage: SetLanguageUseCase,
    private val exportData: ExportDataUseCase,
    private val importData: ImportDataUseCase,
    private val exportDatabase: ExportDatabaseUseCase,
    private val importDatabase: ImportDatabaseUseCase,
    getNotificationSettings: GetNotificationSettingsUseCase,
    private val setNotificationsEnabled: SetNotificationsEnabledUseCase,
    private val setNotificationPurchaseCount: SetNotificationPurchaseCountUseCase,
    observeMutedReminderItems: ObserveMutedReminderItemsUseCase,
    private val notifyAllItems: NotifyAllItemsUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _backupState = MutableStateFlow(BackupUiState())
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = getThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.DARK)

    val themePalette: StateFlow<ThemePalette> = getThemePalette()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemePalette.DEFAULT)

    /**
     * The app's language, read again from the platform on every call: it can also be changed in
     * the system settings, which recreates the screen but not this ViewModel.
     */
    fun currentLanguage(): StateFlow<AppLanguage> = getLanguage()

    val notificationSettings: StateFlow<NotificationSettings> = getNotificationSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificationSettings())

    /** Whether some item isn't notified, so every item can be notified again at once. */
    val hasMutedItems: StateFlow<Boolean> = observeMutedReminderItems()
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onThemeModeSelected(themeMode: ThemeMode) {
        viewModelScope.launch { setThemeMode(themeMode) }
    }

    fun onThemePaletteSelected(palette: ThemePalette) {
        viewModelScope.launch { setThemePalette(palette) }
    }

    fun onLanguageSelected(language: AppLanguage) {
        setLanguage(language)
    }

    /** Turning them on needs the notification permission, so the screen asks for it first. */
    fun onNotificationsEnabledChange(enabled: Boolean) {
        viewModelScope.launch { setNotificationsEnabled(enabled) }
    }

    /** Every item is notified again; there's no opposite, that is turning the reminders off. */
    fun onNotifyAllItemsClick() {
        viewModelScope.launch { notifyAllItems() }
    }

    /** Only counts within the allowed range are saved; the screen flags the others. */
    fun onNotificationPurchaseCountChange(count: Int) {
        if (count !in NotificationSettings.MIN_PURCHASE_COUNT..NotificationSettings.MAX_PURCHASE_COUNT) return
        viewModelScope.launch { setNotificationPurchaseCount(count) }
    }

    /** Reads all the data; the screen then asks where to save it through [BackupUiState.pendingExport]. */
    fun onExportClick() {
        if (_backupState.value.isWorking) return
        _backupState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val content = runCatching { exportData() }.getOrNull()
            _backupState.update {
                if (content != null) {
                    it.copy(isWorking = false, pendingExport = PendingExport(exportFileName(), content))
                } else {
                    it.copy(isWorking = false, message = BackupMessage.EXPORT_FAILED)
                }
            }
        }
    }

    /** The save dialog was opened with the pending export. */
    fun onExportLaunched() {
        _backupState.update { it.copy(pendingExport = null) }
    }

    /** [result] is true once saved and false if the user cancelled. */
    fun onExportResult(result: Result<Boolean>) {
        val message = when {
            result.isFailure -> BackupMessage.EXPORT_FAILED
            result.getOrThrow() -> BackupMessage.EXPORTED
            else -> return
        }
        _backupState.update { it.copy(message = message) }
    }

    /** [result] holds the picked file's contents, or null if the user cancelled. */
    fun onImportFileRead(result: Result<String?>) {
        if (result.isFailure) {
            _backupState.update { it.copy(message = BackupMessage.IMPORT_FAILED) }
            return
        }
        val content = result.getOrThrow() ?: return
        if (_backupState.value.isWorking) return
        _backupState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val imported = runCatching { importData(content) }.isSuccess
            _backupState.update {
                it.copy(isWorking = false, message = if (imported) BackupMessage.IMPORTED else BackupMessage.IMPORT_FAILED)
            }
        }
    }

    /** Copies the database; the screen then asks where to save it through [BackupUiState.pendingDatabaseExport]. */
    fun onExportDatabaseClick() {
        if (_backupState.value.isWorking) return
        _backupState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val fileName = exportFileName("db")
            val path = runCatching { exportDatabase(fileName) }.getOrNull()
            _backupState.update {
                if (path != null) {
                    it.copy(isWorking = false, pendingDatabaseExport = PendingDatabaseExport(fileName, path))
                } else {
                    it.copy(isWorking = false, message = BackupMessage.DATABASE_EXPORT_FAILED)
                }
            }
        }
    }

    /** The save dialog was opened with the pending database export. */
    fun onDatabaseExportLaunched() {
        _backupState.update { it.copy(pendingDatabaseExport = null) }
    }

    /** [result] is true once saved and false if the user cancelled. */
    fun onDatabaseExportResult(result: Result<Boolean>) {
        val message = when {
            result.isFailure -> BackupMessage.DATABASE_EXPORT_FAILED
            result.getOrThrow() -> BackupMessage.DATABASE_EXPORTED
            else -> return
        }
        _backupState.update { it.copy(message = message) }
    }

    /** [result] holds the path of a copy of the picked file, or null if the user cancelled. */
    fun onImportDatabaseFilePicked(result: Result<String?>) {
        if (result.isFailure) {
            _backupState.update { it.copy(message = BackupMessage.DATABASE_IMPORT_FAILED) }
            return
        }
        val path = result.getOrThrow() ?: return
        if (_backupState.value.isWorking) return
        _backupState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val imported = runCatching { importDatabase(path) }.isSuccess
            _backupState.update {
                it.copy(
                    isWorking = false,
                    message = if (imported) BackupMessage.DATABASE_IMPORTED else BackupMessage.DATABASE_IMPORT_FAILED
                )
            }
        }
    }

    fun onBackupMessageShown() {
        _backupState.update { it.copy(message = null) }
    }

    private fun exportFileName(extension: String = "json"): String {
        val today = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        return "lista-de-la-compra-$today.$extension"
    }
}
