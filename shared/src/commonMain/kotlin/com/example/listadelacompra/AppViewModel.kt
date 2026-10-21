package com.example.listadelacompra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.model.ThemePalette
import com.example.listadelacompra.domain.usecase.backup.LoadInitialDataUseCase
import com.example.listadelacompra.domain.usecase.reminder.SyncReminderScheduleUseCase
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemePaletteUseCase
import com.example.listadelacompra.domain.usecase.share.GetReceivedShareUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the whole app depends on: its theme, colors and language, and the work done once on launch. */
class AppViewModel(
    getThemeMode: GetThemeModeUseCase,
    getThemePalette: GetThemePaletteUseCase,
    private val getLanguage: GetLanguageUseCase,
    loadInitialData: LoadInitialDataUseCase,
    syncReminderSchedule: SyncReminderScheduleUseCase,
    getReceivedShare: GetReceivedShareUseCase
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = getThemeMode()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.DARK)

    val themePalette: StateFlow<ThemePalette> = getThemePalette()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemePalette.DEFAULT)

    /** Whether a list or a recipe was received from outside and waits to be added or dismissed. */
    val hasReceivedShare: StateFlow<Boolean> = getReceivedShare()
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        // The screens observe the database, so they show the data as soon as it's inserted.
        viewModelScope.launch { loadInitialData() }
        viewModelScope.launch { syncReminderSchedule() }
    }

    /**
     * The app's language, read again from the platform on every call: it can also be changed in
     * the system settings, which recreates the screen but not this ViewModel.
     */
    fun language(): StateFlow<AppLanguage> = getLanguage()
}
