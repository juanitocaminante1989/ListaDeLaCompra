package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository

/** Saves the colors the app uses. */
class SetThemePaletteUseCase(
    private val repository: AppearanceSettingsRepository
) {
    suspend operator fun invoke(palette: ThemePalette) = repository.setThemePalette(palette)
}
