package com.example.listadelacompra.domain.usecase

import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ViewMode
import com.example.listadelacompra.domain.repository.BackupRepository
import com.example.listadelacompra.domain.repository.SettingsRepository
import com.example.listadelacompra.domain.usecase.backup.LoadInitialDataUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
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
    override suspend fun exportDatabase(fileName: String) = ""
    override suspend fun importDatabase(path: String) = Unit
}

private class FakeSettingsRepository(var initialDataLoaded: Boolean = false) : SettingsRepository {
    override suspend fun isInitialDataLoaded() = initialDataLoaded
    override suspend fun setInitialDataLoaded() {
        initialDataLoaded = true
    }

    override fun getThemeMode(): Flow<ThemeMode> = emptyFlow()
    override suspend fun setThemeMode(themeMode: ThemeMode) = Unit
    override fun getItemsViewMode(): Flow<ViewMode> = emptyFlow()
    override suspend fun setItemsViewMode(viewMode: ViewMode) = Unit
    override fun getLanguage(): StateFlow<AppLanguage> = MutableStateFlow(AppLanguage.SPANISH)
    override fun setLanguage(language: AppLanguage) = Unit
    override fun getReferenceListId(): Flow<Long?> = emptyFlow()
    override suspend fun setReferenceListId(id: Long) = Unit
    override fun getNotificationSettings(): Flow<NotificationSettings> = emptyFlow()
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    override suspend fun getNotifiedReminders(): Set<String> = emptySet()
    override suspend fun setNotifiedReminders(keys: Set<String>) = Unit
}

class LoadInitialDataUseCaseTest {

    @Test
    fun `invoke imports the bundled data once on a fresh install`() = runTest {
        val backup = FakeBackupRepository()
        val settings = FakeSettingsRepository()
        val useCase = LoadInitialDataUseCase(backup, settings) { "initial" }

        useCase()
        useCase()

        assertEquals(listOf("initial"), backup.imported)
        assertTrue(settings.initialDataLoaded)
    }

    @Test
    fun `invoke keeps existing data and doesn't try again`() = runTest {
        val backup = FakeBackupRepository(isEmpty = false)
        val settings = FakeSettingsRepository()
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
        val settings = FakeSettingsRepository()
        val useCase = LoadInitialDataUseCase(backup, settings) { error("missing file") }

        useCase()

        assertFalse(settings.initialDataLoaded)
    }
}
