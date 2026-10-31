package com.example.listadelacompra.domain.usecase.reminder

import com.example.listadelacompra.domain.repository.ItemRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Ids of the existing items the user chose not to be notified about, updated as they or the items
 * change. Every other item is notified while reminders are on.
 */
class ObserveMutedReminderItemsUseCase(
    private val itemRepository: ItemRepository,
    private val settingsRepository: ReminderSettingsRepository
) {
    operator fun invoke(): Flow<Set<Long>> = combine(
        settingsRepository.getMutedReminderItems(),
        itemRepository.getItems()
    ) { muted, items ->
        items.mapNotNullTo(mutableSetOf()) { item -> item.id.takeIf { it in muted } }
    }.distinctUntilChanged()
}
