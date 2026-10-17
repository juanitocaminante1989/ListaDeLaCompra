package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.BackupRepository

/**
 * Replaces all the current data with that of a JSON export. Throws if it is not valid; nothing is
 * changed then.
 */
class ImportDataUseCase(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(content: String) = repository.importData(content)
}
