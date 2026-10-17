package com.example.listadelacompra

import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * The only activity. Draws the edge-to-edge shared UI ([App]) and keeps the launch window theme
 * in sync with the in-app theme.
 */
class MainActivity : ComponentActivity() {

    private val getThemeMode: GetThemeModeUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        syncLaunchWindowTheme()
        setContent {
            App()
        }
    }

    /**
     * The launch window is drawn from XML resources before any app code runs, so it follows the
     * system night mode. On Android 12+ the in-app theme is mirrored to the system so the next
     * launch window matches it; older versions keep following the system setting.
     */
    private fun syncLaunchWindowTheme() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = getSystemService(UiModeManager::class.java)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                getThemeMode().collect { themeMode ->
                    uiModeManager.setApplicationNightMode(
                        if (themeMode == ThemeMode.DARK) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
                    )
                }
            }
        }
    }
}
