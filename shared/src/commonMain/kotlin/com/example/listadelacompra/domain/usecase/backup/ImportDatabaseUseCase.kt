package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.BackupRepository

class ImportDatabaseUseCase(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(path: String) = repository.importDatabase(path)
}
