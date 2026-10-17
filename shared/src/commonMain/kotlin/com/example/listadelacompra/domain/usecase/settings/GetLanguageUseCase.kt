package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository
import kotlinx.coroutines.flow.StateFlow

/** The language of the app, read from the platform. */
class GetLanguageUseCase(
    private val repository: AppearanceSettingsRepository
) {
    operator fun invoke(): StateFlow<AppLanguage> = repository.getLanguage()
}
