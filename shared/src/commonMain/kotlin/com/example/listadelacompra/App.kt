package com.example.listadelacompra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.usecase.backup.LoadInitialDataUseCase
import com.example.listadelacompra.domain.usecase.reminder.SyncReminderScheduleUseCase
import com.example.listadelacompra.domain.usecase.settings.GetLanguageUseCase
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.presentation.navigation.AppNavHost
import com.example.listadelacompra.ui.theme.ListaDelaCompraTheme
import org.koin.compose.koinInject

/**
 * Root of the shared UI, hosted by `MainActivity` on Android and `MainViewController` on iOS.
 *
 * @param onDarkThemeChange lets the host mirror the in-app theme on native chrome (status bar...).
 */
@Composable
fun App(onDarkThemeChange: (Boolean) -> Unit = {}) {
    val getThemeMode = koinInject<GetThemeModeUseCase>()
    val getLanguage = koinInject<GetLanguageUseCase>()
    val loadInitialData = koinInject<LoadInitialDataUseCase>()
    val syncReminderSchedule = koinInject<SyncReminderScheduleUseCase>()
    val themeMode by remember { getThemeMode() }.collectAsStateWithLifecycle(initialValue = ThemeMode.LIGHT)
    val language by remember { getLanguage() }.collectAsStateWithLifecycle()
    val darkTheme = themeMode == ThemeMode.DARK

    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }
    // The screens observe the database, so they show the data as soon as it's inserted.
    LaunchedEffect(Unit) { loadInitialData() }
    LaunchedEffect(Unit) { syncReminderSchedule() }

    ListaDelaCompraTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        // Strings are resolved against the platform locale when they are composed, so everything
        // is recomposed on a language change. The back stack lives outside, so the user stays put.
        key(language) {
            AppNavHost(navController)
        }
    }
}
