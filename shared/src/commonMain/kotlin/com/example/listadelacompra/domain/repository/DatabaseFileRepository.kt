package com.example.listadelacompra.domain.repository

/** The whole database as a SQLite file, to open or edit it in any SQLite tool and bring it back. */
interface DatabaseFileRepository {
    /**
     * Copies the whole SQLite database to a temporary file called [fileName] and returns its path,
     * so it can be opened as is in any SQLite tool.
     */
    suspend fun exportDatabase(fileName: String): String

    /**
     * Replaces all the current data with that of the SQLite file at [path], a previous
     * [exportDatabase] (possibly edited), and deletes the file. Throws if it isn't a database of the
     * same version with valid rows; nothing is changed then.
     */
    suspend fun importDatabase(path: String)
}
