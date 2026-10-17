package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository
import kotlinx.coroutines.flow.Flow

/** The colors the app uses. */
class GetThemePaletteUseCase(
    private val repository: AppearanceSettingsRepository
) {
    operator fun invoke(): Flow<ThemePalette> = repository.getThemePalette()
}
