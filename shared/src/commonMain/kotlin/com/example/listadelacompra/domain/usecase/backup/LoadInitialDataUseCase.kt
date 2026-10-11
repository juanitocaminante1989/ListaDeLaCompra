package com.example.listadelacompra.domain.usecase.backup

import com.example.listadelacompra.domain.repository.BackupRepository
import com.example.listadelacompra.domain.repository.InitialDataRepository
import kotlin.coroutines.cancellation.CancellationException

/**
 * Fills a fresh install with the bundled starter data, so the user doesn't start from an empty
 * app. It's done only once, and only if there is no data yet: users who already had data keep it,
 * and whoever deletes the starter data doesn't get it back on the next launch.
 *
 * @param readInitialData contents of the bundled file, in the export format.
 */
class LoadInitialDataUseCase(
    private val backupRepository: BackupRepository,
    private val initialDataRepository: InitialDataRepository,
    private val readInitialData: suspend () -> String
) {
    suspend operator fun invoke() {
        if (initialDataRepository.isInitialDataLoaded()) return
        try {
            backupRepository.importDataIfEmpty(readInitialData())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A broken bundled file must not keep the app from starting; it's retried next launch.
            return
        }
        initialDataRepository.setInitialDataLoaded()
    }
}
