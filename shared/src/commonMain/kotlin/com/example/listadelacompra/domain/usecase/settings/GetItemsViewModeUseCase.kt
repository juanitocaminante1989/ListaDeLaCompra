package com.example.listadelacompra.domain.usecase.settings

import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.AppearanceSettingsRepository
import kotlinx.coroutines.flow.Flow

class GetItemsViewModeUseCase(
    private val repository: AppearanceSettingsRepository
) {
    operator fun invoke(): Flow<ViewMode> = repository.getItemsViewMode()
}
