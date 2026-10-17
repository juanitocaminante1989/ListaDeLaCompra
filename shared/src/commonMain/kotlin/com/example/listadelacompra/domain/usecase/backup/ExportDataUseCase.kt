package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.BackupRepository

/** Exports all the user's data as the text of a JSON file. */
class ExportDataUseCase(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(): String = repository.exportData()
}
