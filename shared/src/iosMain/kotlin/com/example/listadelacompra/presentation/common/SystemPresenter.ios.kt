package com.example.listadelacompra.presentation.common

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelAlert
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * The window system controllers (share sheet, document picker) are shown in while on screen.
 *
 * Compose keeps sheets and popups in windows of its own, above the app's and without a controller,
 * which take the touches and become the key window when tapped. Presenting from the app's window
 * right after closing a sheet then failed on some devices (nothing showed on iPad), so each system
 * controller gets a clear window of its own above everything, removed when it's closed.
 */
private var presentationWindow: UIWindow? = null

/** The app's own window, made key again when the presentation window goes. */
private var appWindow: UIWindow? = null

/**
 * Shows [controller] in its own window, on the next main loop turn so whatever Compose just closed
 * is already gone. Call [closePresentationWindow] once it's closed; a share sheet does it itself.
 * On iPad a popover (the share sheet) shows in the middle of the screen, without an arrow.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun presentOnTop(controller: UIViewController) {
    dispatch_async(dispatch_get_main_queue()) {
        closePresentationWindow()
        val scenes = UIApplication.sharedApplication.connectedScenes.filterIsInstance<UIWindowScene>()
        val scene = scenes.firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: scenes.firstOrNull()
            ?: return@dispatch_async
        val app = scene.windows.filterIsInstance<UIWindow>().firstOrNull { it.rootViewController != null && !it.isHidden() }
        val host = UIViewController().apply { view.backgroundColor = UIColor.clearColor }
        val window = UIWindow(windowScene = scene).apply {
            windowLevel = UIWindowLevelAlert + 100
            rootViewController = host
            // Follows the in-app theme set on the app's window.
            app?.let { overrideUserInterfaceStyle = it.overrideUserInterfaceStyle }
            makeKeyAndVisible()
        }
        presentationWindow = window
        appWindow = app

        if (controller is UIActivityViewController) {
            controller.completionWithItemsHandler = { _, _, _, _ -> closePresentationWindow() }
        }
        controller.popoverPresentationController?.apply {
            sourceView = host.view
            sourceRect = host.view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
            permittedArrowDirections = 0u
        }
        host.presentViewController(controller, animated = true, completion = null)
    }
}

/** Removes the window [presentOnTop] showed a controller in, once it's closed. */
internal fun closePresentationWindow() {
    val window = presentationWindow ?: return
    presentationWindow = null
    window.setHidden(true)
    window.rootViewController = null
    appWindow?.makeKeyWindow()
    appWindow = null
}
