package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class GetThemeModeUseCase(
    private val repository: SettingsRepository
) {
    operator fun invoke(): Flow<ThemeMode> = repository.getThemeMode()
}
