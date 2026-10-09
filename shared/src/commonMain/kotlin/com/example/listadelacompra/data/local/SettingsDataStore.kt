package com.example.listadelacompra.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

/** File name of the settings DataStore; each platform decides the directory it lives in. */
const val SETTINGS_DATASTORE_FILE = "settings.preferences_pb"

fun createSettingsDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { producePath().toPath() })

class SettingsDataStore(private val dataStore: DataStore<Preferences>) {

    private val isDarkThemeKey = booleanPreferencesKey("is_dark_theme")

    val isDarkTheme: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[isDarkThemeKey] ?: false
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
}
