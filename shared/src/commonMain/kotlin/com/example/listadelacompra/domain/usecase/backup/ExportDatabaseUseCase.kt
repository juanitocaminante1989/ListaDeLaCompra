package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.BackupRepository

class ExportDatabaseUseCase(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(fileName: String): String = repository.exportDatabase(fileName)
}
