package com.example.listadelacompra

import androidx.compose.ui.window.ComposeUIViewController
import com.example.listadelacompra.di.initKoin
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/** Starts dependency injection; called once from the Swift `App` initializer. */
fun startKoin() = initKoin()

/** Hosts the shared Compose UI; used by `ContentView.swift`. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    App(onDarkThemeChange = ::applyInterfaceStyle)
}

/**
 * Makes native chrome (status bar, system pickers) follow the in-app theme instead of the
 * system one. Set on the windows so it also reaches the SwiftUI host controlling the status bar.
 */
private fun applyInterfaceStyle(darkTheme: Boolean) {
    val style = if (darkTheme) UIUserInterfaceStyle.UIUserInterfaceStyleDark else UIUserInterfaceStyle.UIUserInterfaceStyleLight
    UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
        .flatMap { it.windows.filterIsInstance<UIWindow>() }
        .forEach { it.overrideUserInterfaceStyle = style }
}
