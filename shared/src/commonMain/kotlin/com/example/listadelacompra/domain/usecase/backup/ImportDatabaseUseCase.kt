package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.DatabaseFileRepository

/**
 * Replaces all the current data with that of the SQLite file at `path`. Throws if it is not a
 * valid database of the same version.
 */
class ImportDatabaseUseCase(
    private val repository: DatabaseFileRepository
) {
    suspend operator fun invoke(path: String) = repository.importDatabase(path)
}
