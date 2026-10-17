package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository

/** Saves whether the app is light or dark. */
class SetThemeModeUseCase(
    private val repository: AppearanceSettingsRepository
) {
    suspend operator fun invoke(themeMode: ThemeMode) = repository.setThemeMode(themeMode)
}
