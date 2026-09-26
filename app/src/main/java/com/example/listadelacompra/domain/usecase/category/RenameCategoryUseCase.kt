package com.example.listadelacompra.domain.usecase.category

import com.example.listadelacompra.domain.repository.CategoryRepository

class RenameCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(id: Long, name: String) =
        repository.renameCategory(id, name.trim())
}
