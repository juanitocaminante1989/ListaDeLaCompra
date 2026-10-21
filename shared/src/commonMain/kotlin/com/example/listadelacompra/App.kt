package com.example.listadelacompra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.presentation.navigation.AppNavHost
import com.example.listadelacompra.ui.theme.ListaDelaCompraTheme
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root of the shared UI, hosted by `MainActivity` on Android and `MainViewController` on iOS.
 *
 * @param onDarkThemeChange lets the host mirror the in-app theme on native chrome (status bar...).
 */
@Composable
fun App(
    onDarkThemeChange: (Boolean) -> Unit = {},
    viewModel: AppViewModel = koinViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val themePalette by viewModel.themePalette.collectAsStateWithLifecycle()
    // Once per screen, so a language changed in the system settings is picked up when it's recreated.
    val language by remember { viewModel.language() }.collectAsStateWithLifecycle()
    val hasReceivedShare by viewModel.hasReceivedShare.collectAsStateWithLifecycle()
    val darkTheme = themeMode == ThemeMode.DARK

    LaunchedEffect(darkTheme) { onDarkThemeChange(darkTheme) }

    ListaDelaCompraTheme(darkTheme = darkTheme, palette = themePalette) {
        val navController = rememberNavController()
        // Strings are resolved against the platform locale when they are composed, so everything
        // is recomposed on a language change. The back stack lives outside, so the user stays put.
        key(language) {
            AppNavHost(navController, hasReceivedShare)
        }
    }
}
