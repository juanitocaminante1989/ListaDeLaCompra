package com.example.listadelacompra.presentation.settings

/** What the user is told once an export or import finishes. */
enum class BackupMessage {
    EXPORTED,
    EXPORT_FAILED,
    IMPORTED,
    IMPORT_FAILED,
    DATABASE_EXPORTED,
    DATABASE_EXPORT_FAILED,
    DATABASE_IMPORTED,
    DATABASE_IMPORT_FAILED
}

/** An export ready to be saved: the screen opens the save dialog with it. */
data class PendingExport(val fileName: String, val content: String)

/** A copy of the database, in the temporary file at [path], ready to be saved as [fileName]. */
data class PendingDatabaseExport(val fileName: String, val path: String)

/** Where the exports and imports of the settings screen are. */
data class BackupUiState(
    /** True while the data is being read or replaced, so no other export or import starts. */
    val isWorking: Boolean = false,
    val pendingExport: PendingExport? = null,
    val pendingDatabaseExport: PendingDatabaseExport? = null,
    val message: BackupMessage? = null
)
