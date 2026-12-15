import ComposeApp
import FirebaseCore
import GoogleSignIn
import UIKit

/// Bridges the native Google flow to the shared account screen. Kotlin keeps this instance alive.
/// Only returns the tokens; Firebase sign-in or linking happens in the shared repository.
final class GoogleSignInBridgeImpl: NSObject, NativeSignInBridge {
    func request(callback: NativeSignInCallback) {
        Task { @MainActor in
            guard let clientID = FirebaseApp.app()?.options.clientID,
                  let presenter = Self.topViewController()
            else {
                callback.onFailure()
                return
            }
            GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
            GIDSignIn.sharedInstance.signIn(withPresenting: presenter) { result, error in
                if let error = error as? GIDSignInError, error.code == .canceled {
                    callback.onCancelled()
                    return
                }
                guard error == nil,
                      let user = result?.user,
                      let idToken = user.idToken?.tokenString, !idToken.isEmpty
                else {
                    callback.onFailure()
                    return
                }
                callback.onSuccess(
                    credential: ProviderCredentialGoogle(idToken: idToken, accessToken: user.accessToken.tokenString)
                )
            }
        }
    }

    @MainActor
    private static func topViewController() -> UIViewController? {
        let window = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)
        var top = window?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}
