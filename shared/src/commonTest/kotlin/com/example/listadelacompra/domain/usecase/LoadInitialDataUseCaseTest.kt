package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.repository.BackupRepository
import com.example.listadelacompra.domain.repository.InitialDataRepository
import com.example.listadelacompra.domain.usecase.backup.LoadInitialDataUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakeBackupRepository(private val isEmpty: Boolean = true) : BackupRepository {
    val imported = mutableListOf<String>()

    override suspend fun importDataIfEmpty(content: String): Boolean {
        if (!isEmpty) return false
        imported += content
        return true
    }

    override suspend fun exportData() = ""
    override suspend fun importData(content: String) = Unit
}

private class FakeInitialDataRepository(var initialDataLoaded: Boolean = false) : InitialDataRepository {
    override suspend fun isInitialDataLoaded() = initialDataLoaded
    override suspend fun setInitialDataLoaded() {
        initialDataLoaded = true
    }
}

class LoadInitialDataUseCaseTest {

    @Test
    fun `invoke imports the bundled data once on a fresh install`() = runTest {
        val backup = FakeBackupRepository()
        val settings = FakeInitialDataRepository()
        val useCase = LoadInitialDataUseCase(backup, settings) { "initial" }

        useCase()
        useCase()

        assertEquals(listOf("initial"), backup.imported)
        assertTrue(settings.initialDataLoaded)
    }

    @Test
    fun `invoke keeps existing data and doesn't try again`() = runTest {
        val backup = FakeBackupRepository(isEmpty = false)
        val settings = FakeInitialDataRepository()
        var reads = 0
        val useCase = LoadInitialDataUseCase(backup, settings) { reads++; "initial" }

        useCase()
        useCase()

        assertTrue(backup.imported.isEmpty())
        assertTrue(settings.initialDataLoaded)
        assertEquals(1, reads)
    }

    @Test
    fun `invoke retries on the next launch if the file can't be read`() = runTest {
        val backup = FakeBackupRepository()
        val settings = FakeInitialDataRepository()
        val useCase = LoadInitialDataUseCase(backup, settings) { error("missing file") }

        useCase()

        assertFalse(settings.initialDataLoaded)
    }
}
