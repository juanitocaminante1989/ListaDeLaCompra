package com.example.listadelacompra.domain.repository

/** Turns all the user's data into a file's contents and back, to move it to another device. */
interface BackupRepository {
    /** Every list, item, category, supermarket and purchase record, as JSON. */
    suspend fun exportData(): String

    /**
     * Replaces all the current data with that of [content], a previous [exportData].
     * Throws if [content] isn't a valid export; nothing is changed then.
     */
    suspend fun importData(content: String)

    /**
     * Like [importData], but only if there is no data at all, so nothing the user created is lost.
     * Returns whether it was imported.
     */
    suspend fun importDataIfEmpty(content: String): Boolean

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
