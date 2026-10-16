package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.repository.ListSettingsRepository
import kotlinx.coroutines.flow.Flow

/** The id of the list pinned to be always featured, if any; see [ListSettingsRepository.getPinnedListId]. */
class GetPinnedListIdUseCase(
    private val repository: ListSettingsRepository
) {
    operator fun invoke(): Flow<Long?> = repository.getPinnedListId()
}
