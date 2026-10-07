package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.BackupRepository

class ImportDataUseCase(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(content: String) = repository.importData(content)
}
