package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** How the app looks: theme, language and how the items of a list are shown. */
interface AppearanceSettingsRepository {
    fun getThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)

    fun getItemsViewMode(): Flow<ViewMode>
    suspend fun setItemsViewMode(viewMode: ViewMode)

    fun getLanguage(): StateFlow<AppLanguage>
    fun setLanguage(language: AppLanguage)
}
