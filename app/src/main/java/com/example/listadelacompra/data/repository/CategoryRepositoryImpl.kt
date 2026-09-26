package com.example.listadelacompra.data.repository

import com.example.listadelacompra.data.local.dao.CategoryDao
import com.example.listadelacompra.data.local.entity.CategoryEntity
import com.example.listadelacompra.data.mapper.toDomain
import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
}
