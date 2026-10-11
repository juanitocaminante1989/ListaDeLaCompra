package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.DatabaseFileRepository

class ImportDatabaseUseCase(
    private val repository: DatabaseFileRepository
) {
    suspend operator fun invoke(path: String) = repository.importDatabase(path)
}
