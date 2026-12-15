import UIKit
import SwiftUI
import ComposeApp

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        #if DEBUG
        MainViewControllerKt.mainViewController(debug: true, appleSignIn: AppleSignInBridgeImpl(), googleSignIn: GoogleSignInBridgeImpl(), appleTokenRevoke: AppleTokenRevokeBridgeImpl(), appCheck: AppCheckTokenBridgeImpl())
        #else
        MainViewControllerKt.mainViewController(debug: false, appleSignIn: AppleSignInBridgeImpl(), googleSignIn: GoogleSignInBridgeImpl(), appleTokenRevoke: AppleTokenRevokeBridgeImpl(), appCheck: AppCheckTokenBridgeImpl())
        #endif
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


