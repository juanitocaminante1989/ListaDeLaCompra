package com.example.listadelacompra.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

/** File name of the settings DataStore; each platform decides the directory it lives in. */
const val SETTINGS_DATASTORE_FILE = "settings.preferences_pb"

/**
 * Creates the settings DataStore in the file [producePath] returns; each platform decides the
 * directory.
 */
fun createSettingsDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })

/**
 * Typed access to the settings kept in a [DataStore]: a key, a flow and a setter for each one.
 * Enums are saved by name.
 */
class SettingsDataStore(private val dataStore: DataStore<Preferences>) {

    private val isDarkThemeKey = booleanPreferencesKey("is_dark_theme")

    val isDarkTheme: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[isDarkThemeKey] ?: true
    }

    private val themePaletteKey = stringPreferencesKey("theme_palette")

    /** Raw name of the saved palette, or null if the user never chose one. */
    val themePalette: Flow<String?> = dataStore.data.map { preferences ->
        preferences[themePaletteKey]
    }

    suspend fun setThemePalette(name: String) {
        dataStore.edit { preferences ->
            preferences[themePaletteKey] = name
        }
    }

    private val itemsViewModeKey = stringPreferencesKey("items_view_mode")

    /** Raw name of the saved view mode, or null if the user never chose one. */
    val itemsViewMode: Flow<String?> = dataStore.data.map { preferences ->
        preferences[itemsViewModeKey]
    }

    suspend fun setItemsViewMode(name: String) {
        dataStore.edit { preferences ->
            preferences[itemsViewModeKey] = name
        }
    }

    suspend fun setDarkTheme(isDarkTheme: Boolean) {
        dataStore.edit { preferences ->
            preferences[isDarkThemeKey] = isDarkTheme
        }
    }

    private val initialDataLoadedKey = booleanPreferencesKey("initial_data_loaded")

    /** Whether the app already decided, once, if the initial data had to be loaded. */
    suspend fun isInitialDataLoaded(): Boolean =
        dataStore.data.first()[initialDataLoadedKey] ?: false

    suspend fun setInitialDataLoaded() {
        dataStore.edit { preferences ->
            preferences[initialDataLoadedKey] = true
        }
    }

    private val notificationsEnabledKey = booleanPreferencesKey("notifications_enabled")
    private val notificationPurchaseCountKey = intPreferencesKey("notification_purchase_count")
    private val notifiedRemindersKey = stringSetPreferencesKey("notified_reminders")

    val notificationsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[notificationsEnabledKey] ?: false
    }

    /** How many of the latest purchases reminders are computed from, or null if never chosen. */
    val notificationPurchaseCount: Flow<Int?> = dataStore.data.map { preferences ->
        preferences[notificationPurchaseCountKey]
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[notificationsEnabledKey] = enabled
        }
    }

    suspend fun setNotificationPurchaseCount(count: Int) {
        dataStore.edit { preferences ->
            preferences[notificationPurchaseCountKey] = count
        }
    }

    /** Keys of the reminders already notified; see [com.example.listadelacompra.domain.repository.ReminderSettingsRepository.getNotifiedReminders]. */
    suspend fun getNotifiedReminders(): Set<String> =
        dataStore.data.first()[notifiedRemindersKey] ?: emptySet()

    suspend fun setNotifiedReminders(keys: Set<String>) {
        dataStore.edit { preferences ->
            preferences[notifiedRemindersKey] = keys
        }
    }

    private val mutedReminderItemsKey = stringSetPreferencesKey("muted_reminder_items")

    /** Ids of the items the user chose not to be notified about; saved as strings. */
    val mutedReminderItems: Flow<Set<Long>> = dataStore.data.map { preferences ->
        preferences[mutedReminderItemsKey].orEmpty().mapNotNullTo(mutableSetOf()) { it.toLongOrNull() }
    }

    /** Applies [transform] to the muted item ids in one edit, so concurrent changes aren't lost. */
    suspend fun updateMutedReminderItems(transform: (Set<Long>) -> Set<Long>) {
        dataStore.edit { preferences ->
            val current = preferences[mutedReminderItemsKey].orEmpty().mapNotNullTo(mutableSetOf()) { it.toLongOrNull() }
            preferences[mutedReminderItemsKey] = transform(current).mapTo(mutableSetOf()) { it.toString() }
        }
    }

    private val referenceListIdKey = longPreferencesKey("reference_list_id")

    /** The list recipes and the diet are compared with, or null if the user never chose one. */
    val referenceListId: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[referenceListIdKey]
    }

    suspend fun setReferenceListId(id: Long) {
        dataStore.edit { preferences ->
            preferences[referenceListIdKey] = id
        }
    }

    private val mealPlanViewKey = stringPreferencesKey("meal_plan_view")

    /** Raw name of the saved view of the diet tab, or null if the user never chose one. */
    val mealPlanView: Flow<String?> = dataStore.data.map { preferences ->
        preferences[mealPlanViewKey]
    }

    suspend fun setMealPlanView(name: String) {
        dataStore.edit { preferences ->
            preferences[mealPlanViewKey] = name
        }
    }

    private val pinnedListIdKey = longPreferencesKey("pinned_list_id")

    /** The list pinned to be always featured, or null if none is. */
    val pinnedListId: Flow<Long?> = dataStore.data.map { preferences ->
        preferences[pinnedListIdKey]
    }

    suspend fun setPinnedListId(id: Long?) {
        dataStore.edit { preferences ->
            if (id == null) preferences.remove(pinnedListIdKey) else preferences[pinnedListIdKey] = id
        }
    }
}
