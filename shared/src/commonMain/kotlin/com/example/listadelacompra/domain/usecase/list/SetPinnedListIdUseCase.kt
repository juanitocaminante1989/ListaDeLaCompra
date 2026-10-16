package com.example.listadelacompra.domain.usecase.list

import com.example.listadelacompra.domain.repository.ListSettingsRepository

/** Pins the list [id] to be always featured, unpinning any other; null unpins it. */
class SetPinnedListIdUseCase(
    private val repository: ListSettingsRepository
) {
    suspend operator fun invoke(id: Long?) = repository.setPinnedListId(id)
}
