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
            // A list or a recipe shared in the app's own format, opened from another app.
            .onOpenURL { url in
                MainViewControllerKt.receiveSharedFile(url: url)
            }
    }
}
