package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.DatabaseFileRepository

/** Copies the whole database to a temporary SQLite file called `fileName` and returns its path. */
class ExportDatabaseUseCase(
    private val repository: DatabaseFileRepository
) {
    suspend operator fun invoke(fileName: String): String = repository.exportDatabase(fileName)
}
