package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.model.Category
import com.example.listadelacompra.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow

/** The categories, sorted by name. */
class GetCategoriesUseCase(
    private val repository: CategoryRepository
) {
    operator fun invoke(): Flow<List<Category>> = repository.getCategories()
}
