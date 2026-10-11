package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.AppLocaleStore
import com.example.listadelacompra.data.local.SettingsDataStore
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val settingsDataStore: SettingsDataStore,
    private val localeStore: AppLocaleStore
) : SettingsRepository {

    private val language = MutableStateFlow(readLanguage())

    override fun getThemeMode(): Flow<ThemeMode> = settingsDataStore.isDarkTheme.map { isDark ->
        if (isDark) ThemeMode.DARK else ThemeMode.LIGHT
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        settingsDataStore.setDarkTheme(themeMode == ThemeMode.DARK)
    }

    override fun getItemsViewMode(): Flow<ViewMode> = settingsDataStore.itemsViewMode.map { name ->
        ViewMode.entries.firstOrNull { it.name == name } ?: ViewMode.FLAT
    }

    override suspend fun setItemsViewMode(viewMode: ViewMode) {
        settingsDataStore.setItemsViewMode(viewMode.name)
    }

    override suspend fun isInitialDataLoaded(): Boolean = settingsDataStore.isInitialDataLoaded()

    override suspend fun setInitialDataLoaded() {
        settingsDataStore.setInitialDataLoaded()
    }

    override fun getNotificationSettings(): Flow<NotificationSettings> =
        combine(settingsDataStore.notificationsEnabled, settingsDataStore.notificationPurchaseCount) { enabled, count ->
            NotificationSettings(
                enabled = enabled,
                purchaseCount = count ?: NotificationSettings.DEFAULT_PURCHASE_COUNT
            )
        }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        settingsDataStore.setNotificationsEnabled(enabled)
    }

    override suspend fun setNotificationPurchaseCount(count: Int) {
        settingsDataStore.setNotificationPurchaseCount(count)
    }

    override suspend fun getNotifiedReminders(): Set<String> = settingsDataStore.getNotifiedReminders()

    override suspend fun setNotifiedReminders(keys: Set<String>) {
        settingsDataStore.setNotifiedReminders(keys)
    }

    override fun getReferenceListId(): Flow<Long?> = settingsDataStore.referenceListId

    override suspend fun setReferenceListId(id: Long) {
        settingsDataStore.setReferenceListId(id)
    }

    /**
     * The platform stays the source of truth: it's re-read on every call because the language can
     * also be changed outside the app (system settings), and the flow only mirrors it so the UI can
     * react on platforms that don't recreate the screen on a change (iOS).
     */
    override fun getLanguage(): StateFlow<AppLanguage> {
        language.value = readLanguage()
        return language.asStateFlow()
    }

    override fun setLanguage(language: AppLanguage) {
        localeStore.setLanguageTag(language.tag)
        this.language.value = language
    }

    private fun readLanguage(): AppLanguage =
        AppLanguage.fromTag(localeStore.getLanguageTag()?.substringBefore('-')?.ifBlank { null })
}
