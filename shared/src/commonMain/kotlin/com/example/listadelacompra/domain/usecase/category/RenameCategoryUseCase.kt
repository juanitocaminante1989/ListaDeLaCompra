package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.repository.CategoryRepository

/** Renames a category. Ignored if another one already has that name. */
class RenameCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(id: Long, name: String) =
        repository.renameCategory(id, name.trim())
}
