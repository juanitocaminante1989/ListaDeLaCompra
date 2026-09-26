package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.repository.CategoryRepository

class CreateCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(name: String): Long =
        repository.createCategory(name.trim())
}
