import SwiftUI
import UIKit
import Shared

/// Hosts the shared Compose Multiplatform UI.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        // Compose handles the insets (status bar, keyboard...) itself.
        ComposeView()
            .ignoresSafeArea()
            // A list or a recipe shared as a link in the app's own format, opened from another app.
            .onOpenURL { url in
                MainViewControllerKt.receiveSharedLink(url: url)
            }
    }
}
