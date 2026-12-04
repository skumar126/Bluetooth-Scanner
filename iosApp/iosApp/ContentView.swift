import SwiftUI
import UIKit
import BluetoothScannerShared

struct ContentView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        AppViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        // The Compose UI owns its own state; nothing to update from SwiftUI.
    }
}
