package com.example.listadelacompra

import android.app.UiModeManager
import android.content.Intent
import android.net.Uri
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
import com.example.listadelacompra.domain.usecase.share.ReceiveSharedFileUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * The only activity. Draws the edge-to-edge shared UI ([App]), keeps the launch window theme in
 * sync with the in-app theme and receives the files shared in the app's own format.
 */
class MainActivity : ComponentActivity() {

    private val getThemeMode: GetThemeModeUseCase by inject()
    private val receiveSharedFile: ReceiveSharedFileUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        syncLaunchWindowTheme()
        // Recreated after a configuration change, the file was already received.
        if (savedInstanceState == null) handleSharedFile(intent)
        setContent {
            App()
        }
    }

    // The activity is single task: a file opened while the app is running arrives here.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSharedFile(intent)
    }

    /** Reads the file of a `VIEW` intent and hands its text to the shared code, which checks it. */
    private fun handleSharedFile(intent: Intent?) {
        val uri = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return
        lifecycleScope.launch {
            val text = withContext(Dispatchers.IO) { readText(uri) }
            receiveSharedFile(text)
        }
    }

    /** The file's text, or null if it can't be read or is too big to be a shared list or recipe. */
    private fun readText(uri: Uri): String? = try {
        contentResolver.openInputStream(uri)?.use { input ->
            val bytes = ByteArrayOutputStream()
            val chunk = ByteArray(8 * 1024)
            while (bytes.size() <= MAX_SHARED_FILE_BYTES) {
                val read = input.read(chunk)
                if (read < 0) break
                bytes.write(chunk, 0, read)
            }
            if (bytes.size() > MAX_SHARED_FILE_BYTES) null else bytes.toByteArray().decodeToString()
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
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

    private companion object {
        const val MAX_SHARED_FILE_BYTES = 1024 * 1024
    }
}
