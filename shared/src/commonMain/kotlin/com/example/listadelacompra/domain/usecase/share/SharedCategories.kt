package com.example.listadelacompra.domain.usecase.share

import com.example.listadelacompra.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * The categories of what is added from a shared file, found by name ignoring case and created
 * the first time a missing one is needed.
 */
internal class SharedCategories(private val repository: CategoryRepository) {
    private var idsByName: MutableMap<String, Long>? = null

    suspend fun idFor(name: String?): Long? {
        val trimmed = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val ids = idsByName
            ?: repository.getCategories().first().associateTo(mutableMapOf()) { it.name.lowercase() to it.id }
                .also { idsByName = it }
        return ids.getOrPut(trimmed.lowercase()) { repository.createCategory(trimmed) }
    }
}

/** Every category's name by its id, to send the names along with what is shared. */
internal suspend fun CategoryRepository.namesById(): Map<Long, String> =
    getCategories().first().associate { it.id to it.name }
