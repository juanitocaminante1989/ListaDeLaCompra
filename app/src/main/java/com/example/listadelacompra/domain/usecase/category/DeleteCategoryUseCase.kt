package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.repository.CategoryRepository

class DeleteCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteCategory(id)
}
