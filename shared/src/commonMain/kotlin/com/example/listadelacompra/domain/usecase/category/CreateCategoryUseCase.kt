package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.repository.CategoryRepository

/** Creates a category called `name` (trimmed), or returns the id of the one that already has that name. */
class CreateCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(name: String): Long =
        repository.createCategory(name.trim())
}
