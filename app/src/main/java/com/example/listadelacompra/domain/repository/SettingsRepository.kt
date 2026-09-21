package com.example.listadelacompra.domain.repository

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun getThemeMode(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)

    fun getLanguage(): AppLanguage
    fun setLanguage(language: AppLanguage)
}
