package com.example.listadelacompra.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.listadelacompra.domain.model.AppLanguage
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.domain.usecase.settings.SetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.SetThemeModeUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    getThemeMode: GetThemeModeUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val getLanguage: GetLanguageUseCase,
    private val setLanguage: SetLanguageUseCase
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = getThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.LIGHT)

    val currentLanguage: StateFlow<AppLanguage> get() = getLanguage()

    fun onThemeModeSelected(themeMode: ThemeMode) {
        viewModelScope.launch { setThemeMode(themeMode) }
    }

    fun onLanguageSelected(language: AppLanguage) {
        setLanguage(language)
    }
}
