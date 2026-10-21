package com.example.listadelacompra

import androidx.compose.ui.window.ComposeUIViewController
import com.example.listadelacompra.di.initKoin
import com.example.listadelacompra.domain.usecase.share.ReceiveSharedLinkUseCase
import org.koin.mp.KoinPlatform
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/** Starts dependency injection; called once from the Swift `App` initializer. */
fun startKoin() = initKoin()

/**
 * Hands the [url] the app was opened with from another one to the shared code, which checks it's a
 * list or a recipe shared as a link in the app's format. Called from `ContentView.swift`.
 */
fun receiveSharedLink(url: NSURL) {
    KoinPlatform.getKoin().get<ReceiveSharedLinkUseCase>()(url.absoluteString ?: return)
}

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
