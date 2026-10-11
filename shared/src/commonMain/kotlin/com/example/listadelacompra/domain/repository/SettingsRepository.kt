package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    fun getThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)

    fun getItemsViewMode(): Flow<ViewMode>
    suspend fun setItemsViewMode(viewMode: ViewMode)

    fun getLanguage(): StateFlow<AppLanguage>
    fun setLanguage(language: AppLanguage)

    /** True once the initial data was loaded, or skipped because the user already had data. */
    suspend fun isInitialDataLoaded(): Boolean
    suspend fun setInitialDataLoaded()

    fun getNotificationSettings(): Flow<NotificationSettings>
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setNotificationPurchaseCount(count: Int)

    /**
     * Reminders already notified, as `itemId:lastPurchaseAt` keys: each is notified once per
     * purchase, and a new purchase starts a new key.
     */
    suspend fun getNotifiedReminders(): Set<String>
    suspend fun setNotifiedReminders(keys: Set<String>)

    /**
     * The list the ingredients of recipes and of the diet are compared with, to know what is
     * missing; null if the user never chose one. It may point to a list that no longer exists.
     */
    fun getReferenceListId(): Flow<Long?>
    suspend fun setReferenceListId(id: Long)
}
