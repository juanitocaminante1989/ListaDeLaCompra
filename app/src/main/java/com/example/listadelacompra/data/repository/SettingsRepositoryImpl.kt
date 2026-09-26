package com.example.listadelacompra.data.repository

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.listadelacompra.data.local.SettingsDataStore
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val settingsDataStore: SettingsDataStore
) : SettingsRepository {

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

    override fun getLanguage(): AppLanguage {
        val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-')
        return AppLanguage.fromTag(currentTag.ifBlank { null })
    }

    override fun setLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
    }
}
