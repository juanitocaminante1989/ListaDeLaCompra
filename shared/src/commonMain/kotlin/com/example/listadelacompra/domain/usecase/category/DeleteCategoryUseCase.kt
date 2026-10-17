package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.repository.CategoryRepository

/** Deletes a category; its items are left without category. */
class DeleteCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteCategory(id)
}
