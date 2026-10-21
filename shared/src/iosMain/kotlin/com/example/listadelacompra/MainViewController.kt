package com.example.listadelacompra

import androidx.compose.ui.window.ComposeUIViewController
import com.example.listadelacompra.di.initKoin
import com.example.listadelacompra.domain.usecase.share.ReceiveSharedFileUseCase
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.mp.KoinPlatform
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/** Starts dependency injection; called once from the Swift `App` initializer. */
fun startKoin() = initKoin()

/**
 * Hands the file at [url], opened with the app from another one, to the shared code, which checks
 * it's a list or a recipe shared in the app's format. Called from `ContentView.swift`. The copy iOS
 * makes for the app is deleted once read.
 */
@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
fun receiveSharedFile(url: NSURL) {
    val scoped = url.startAccessingSecurityScopedResource()
    val data = NSData.dataWithContentsOfURL(url)
    if (scoped) url.stopAccessingSecurityScopedResource()
    if (url.path?.contains("/Inbox/") == true) NSFileManager.defaultManager.removeItemAtURL(url, error = null)
    val text = data?.takeIf { it.length <= MAX_SHARED_FILE_BYTES }
        ?.let { NSString.create(data = it, encoding = NSUTF8StringEncoding)?.toString() }
    KoinPlatform.getKoin().get<ReceiveSharedFileUseCase>()(text)
}

private const val MAX_SHARED_FILE_BYTES: ULong = 1_048_576u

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
