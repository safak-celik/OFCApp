import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.mainViewController(appleSignIn: AppleSignInBridgeImpl(), googleSignIn: GoogleSignInBridgeImpl(), appleTokenRevoke: AppleTokenRevokeBridgeImpl(), appCheck: AppCheckTokenBridgeImpl())
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @Environment(\.sizeCategory) private var sizeCategory

    var body: some View {
        ComposeView()
            // Recreate the hosting controller when Dynamic Type changes.
            .id(sizeCategory)
            .ignoresSafeArea()
    }
}


