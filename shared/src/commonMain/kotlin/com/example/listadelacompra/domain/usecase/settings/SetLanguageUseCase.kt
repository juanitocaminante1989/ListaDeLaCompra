package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository

/** Changes the language of the app. */
class SetLanguageUseCase(
    private val repository: AppearanceSettingsRepository
) {
    operator fun invoke(language: AppLanguage) = repository.setLanguage(language)
}
