package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository

/** Saves how the items of a list are shown. */
class SetItemsViewModeUseCase(
    private val repository: AppearanceSettingsRepository
) {
    suspend operator fun invoke(viewMode: ViewMode) = repository.setItemsViewMode(viewMode)
}
