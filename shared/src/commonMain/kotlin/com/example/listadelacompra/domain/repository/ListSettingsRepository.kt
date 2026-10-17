package com.example.listadelacompra.domain.repository

import kotlinx.coroutines.flow.Flow

/** Settings about the shopping lists. */
interface ListSettingsRepository {
    /**
     * The list the user pinned to be always featured, or null if none is. It may point to a list
     * that no longer exists.
     */
    fun getPinnedListId(): Flow<Long?>
    /** Pins [id], replacing the pinned list; null unpins it. */
    suspend fun setPinnedListId(id: Long?)
}
