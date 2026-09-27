package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.SettingsRepository

class SetItemsViewModeUseCase(
    private val repository: SettingsRepository
) {
    suspend operator fun invoke(viewMode: ViewMode) = repository.setItemsViewMode(viewMode)
}
