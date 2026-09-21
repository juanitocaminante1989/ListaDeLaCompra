package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.repository.SettingsRepository

class SetLanguageUseCase(
    private val repository: SettingsRepository
) {
    operator fun invoke(language: AppLanguage) = repository.setLanguage(language)
}
