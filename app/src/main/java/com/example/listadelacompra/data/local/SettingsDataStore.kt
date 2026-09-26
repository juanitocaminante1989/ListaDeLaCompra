package com.example.listadelacompra.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    private val isDarkThemeKey = booleanPreferencesKey("is_dark_theme")

    val isDarkTheme: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[isDarkThemeKey] ?: false
    }

    private val itemsViewModeKey = stringPreferencesKey("items_view_mode")

    /** Raw name of the saved view mode, or null if the user never chose one. */
    val itemsViewMode: Flow<String?> = context.settingsDataStore.data.map { preferences ->
        preferences[itemsViewModeKey]
    }

    suspend fun setItemsViewMode(name: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[itemsViewModeKey] = name
        }
    }

    suspend fun setDarkTheme(isDarkTheme: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[isDarkThemeKey] = isDarkTheme
        }
    }
}
