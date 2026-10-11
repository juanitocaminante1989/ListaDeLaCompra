package com.example.listadelacompra.domain.repository

/** Turns all the user's data into a JSON file's contents and back, to move it to another device. */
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
}
