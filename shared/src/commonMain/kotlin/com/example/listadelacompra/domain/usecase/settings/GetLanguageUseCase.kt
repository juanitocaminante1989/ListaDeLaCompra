package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

class GetLanguageUseCase(
    private val repository: SettingsRepository
) {
    operator fun invoke(): StateFlow<AppLanguage> = repository.getLanguage()
}
