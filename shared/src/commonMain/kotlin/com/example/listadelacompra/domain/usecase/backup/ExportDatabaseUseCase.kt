package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.DatabaseFileRepository

class ExportDatabaseUseCase(
    private val repository: DatabaseFileRepository
) {
    suspend operator fun invoke(fileName: String): String = repository.exportDatabase(fileName)
}
