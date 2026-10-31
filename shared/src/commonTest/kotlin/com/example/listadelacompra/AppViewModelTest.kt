package com.example.listadelacompra

import com.example.listadelacompra.data.repository.SharedContentRepositoryImpl
import com.example.listadelacompra.domain.model.NotificationSettings
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.domain.reminder.ReminderScheduler
import com.example.listadelacompra.domain.repository.BackupRepository
import com.example.listadelacompra.domain.repository.InitialDataRepository
import com.example.listadelacompra.domain.repository.ReminderSettingsRepository
import com.example.listadelacompra.domain.usecase.backup.LoadInitialDataUseCase
import com.example.listadelacompra.domain.usecase.fakes.InMemoryAppearance
import com.example.listadelacompra.domain.usecase.reminder.SyncReminderScheduleUseCase
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemePaletteUseCase
import com.example.listadelacompra.domain.usecase.share.GetReceivedShareUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private class StarterData : BackupRepository, InitialDataRepository {
    var imports = 0
    private var loaded = false

    override suspend fun exportData() = ""
    override suspend fun importData(content: String) = Unit
    override suspend fun importDataIfEmpty(content: String): Boolean {
        imports++
        return true
    }

    override suspend fun isInitialDataLoaded() = loaded
    override suspend fun setInitialDataLoaded() {
        loaded = true
    }
}

private class Reminders(private val enabled: Boolean) : ReminderSettingsRepository, ReminderScheduler {
    var scheduled = 0

    override fun getNotificationSettings(): Flow<NotificationSettings> = flowOf(NotificationSettings(enabled = enabled))
    override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
    override suspend fun setNotificationPurchaseCount(count: Int) = Unit
    override fun getMutedReminderItems(): Flow<Set<Long>> = flowOf(emptySet())
    override suspend fun setReminderItemMuted(itemId: Long, muted: Boolean) = Unit
    override suspend fun unmuteAllReminderItems() = Unit
    override suspend fun getNotifiedReminders(): Set<String> = emptySet()
    override suspend fun setNotifiedReminders(keys: Set<String>) = Unit

    override fun schedule() {
        scheduled++
    }

    override fun cancel() = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private val appearance = InMemoryAppearance()
    private val starterData = StarterData()
    private val reminders = Reminders(enabled = true)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AppViewModel(
        getThemeMode = GetThemeModeUseCase(appearance),
        getThemePalette = GetThemePaletteUseCase(appearance),
        getLanguage = GetLanguageUseCase(appearance),
        loadInitialData = LoadInitialDataUseCase(starterData, starterData) { "{}" },
        syncReminderSchedule = SyncReminderScheduleUseCase(reminders, reminders),
        getReceivedShare = GetReceivedShareUseCase(SharedContentRepositoryImpl())
    )

    @Test
    fun `launching loads the starter data and schedules the reminders once`() {
        viewModel()

        assertEquals(1, starterData.imports)
        assertEquals(1, reminders.scheduled)
    }

    @Test
    fun `the theme follows the saved setting`() {
        val viewModel = viewModel()

        appearance.themeMode.value = ThemeMode.LIGHT

        assertEquals(ThemeMode.LIGHT, viewModel.themeMode.value)
    }

    @Test
    fun `the colors follow the saved palette`() {
        val viewModel = viewModel()

        appearance.themePalette.value = ThemePalette.TIDE

        assertEquals(ThemePalette.TIDE, viewModel.themePalette.value)
    }
}
