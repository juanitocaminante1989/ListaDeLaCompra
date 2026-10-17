package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.CategoryDao
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Categories over [CategoryDao]. Names are unique ignoring case. */
class CategoryRepositoryImpl(
    private val dao: CategoryDao
) : CategoryRepository {

    override fun getCategories(): Flow<List<Category>> =
        dao.getAll().map { entities -> entities.map { it.toDomain() } }

    // Names are unique (case-insensitive): creating an existing one returns its id instead of duplicating.
    override suspend fun createCategory(name: String): Long {
        dao.findIdByName(name)?.let { return it }
        return dao.insert(CategoryEntity(name = name))
    }

    // Renaming to a name already used by another category is ignored, keeping names unique.
    override suspend fun renameCategory(id: Long, name: String) {
        val existingId = dao.findIdByName(name)
        if (existingId == null || existingId == id) dao.rename(id, name)
    }

    // Items of the deleted category become "no category" (ON DELETE SET NULL).
    override suspend fun deleteCategory(id: Long) = dao.deleteById(id)
}
