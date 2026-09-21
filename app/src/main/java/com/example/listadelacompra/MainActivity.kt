package com.example.listadelacompra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.listadelacompra.domain.model.ThemeMode
import com.example.listadelacompra.domain.usecase.settings.GetThemeModeUseCase
import com.example.listadelacompra.presentation.navigation.AppNavHost
import com.example.listadelacompra.ui.theme.ListaDelaCompraTheme
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val getThemeMode: GetThemeModeUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by getThemeMode().collectAsStateWithLifecycle(initialValue = ThemeMode.LIGHT)
            ListaDelaCompraTheme(darkTheme = themeMode == ThemeMode.DARK) {
                AppNavHost()
            }
        }
    }
}
