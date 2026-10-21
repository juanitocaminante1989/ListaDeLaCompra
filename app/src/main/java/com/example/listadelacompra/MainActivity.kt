package com.example.listadelacompra

import android.app.UiModeManager
import android.content.Intent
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
import com.example.listadelacompra.domain.usecase.share.ReceiveSharedLinkUseCase
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * The only activity. Draws the edge-to-edge shared UI ([App]), keeps the launch window theme in
 * sync with the in-app theme and receives the links shared in the app's own format.
 */
class MainActivity : ComponentActivity() {

    private val getThemeMode: GetThemeModeUseCase by inject()
    private val receiveSharedLink: ReceiveSharedLinkUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        syncLaunchWindowTheme()
        // Recreated after a configuration change, the link was already received.
        if (savedInstanceState == null) handleSharedLink(intent)
        setContent {
            App()
        }
    }

    // The activity is single task: a link opened while the app is running arrives here.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSharedLink(intent)
    }

    /** Hands the link of a `VIEW` intent to the shared code, which checks it. */
    private fun handleSharedLink(intent: Intent?) {
        val link = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString ?: return
        receiveSharedLink(link)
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
