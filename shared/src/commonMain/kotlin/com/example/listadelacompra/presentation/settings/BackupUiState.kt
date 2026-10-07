package com.example.listadelacompra.presentation.settings

/** What the user is told once an export or import finishes. */
enum class BackupMessage { EXPORTED, EXPORT_FAILED, IMPORTED, IMPORT_FAILED }

/** An export ready to be saved: the screen opens the save dialog with it. */
data class PendingExport(val fileName: String, val content: String)

data class BackupUiState(
    /** True while the data is being read or replaced, so no other export or import starts. */
    val isWorking: Boolean = false,
    val pendingExport: PendingExport? = null,
    val message: BackupMessage? = null
)
