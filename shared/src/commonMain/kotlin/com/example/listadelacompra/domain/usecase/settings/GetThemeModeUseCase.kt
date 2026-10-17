package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository
import kotlinx.coroutines.flow.Flow

/** Whether the app is light or dark. */
class GetThemeModeUseCase(
    private val repository: AppearanceSettingsRepository
) {
    operator fun invoke(): Flow<ThemeMode> = repository.getThemeMode()
}
