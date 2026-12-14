import AuthenticationServices
import ComposeApp
import FirebaseAuth
import CryptoKit
import Foundation
import Security
import UIKit

enum AppleSignInError: Error {
    case alreadyInProgress
    case secureRandomFailed(OSStatus)
    case cancelled
    case invalidCredential
    case authorizationFailed(Error)
}

// Keep this instance alive until its completion handler is called.
@MainActor
final class AppleSignIn: NSObject, ASAuthorizationControllerDelegate {
    private var completion: ((Result<ProviderCredentialApple, AppleSignInError>) -> Void)?
    private var rawNonce: String?
    private var controller: ASAuthorizationController?
    private var presentationContext: ApplePresentationContext?

    func request(in window: UIWindow, completion: @escaping (Result<ProviderCredentialApple, AppleSignInError>) -> Void) {
        guard self.completion == nil else {
            completion(.failure(.alreadyInProgress))
            return
        }

        var bytes = [UInt8](repeating: 0, count: 32)
        let status = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        guard status == errSecSuccess else {
            completion(.failure(.secureRandomFailed(status)))
            return
        }
        let nonce = bytes.map { String(format: "%02x", $0) }.joined()
        let hashedNonce = SHA256.hash(data: Data(nonce.utf8)).map { String(format: "%02x", $0) }.joined()
        let request = ASAuthorizationAppleIDProvider().createRequest()
        request.requestedScopes = [.email]
        request.nonce = hashedNonce

        let context = ApplePresentationContext(window: window)
        let controller = ASAuthorizationController(authorizationRequests: [request])
        controller.delegate = self
        controller.presentationContextProvider = context
        self.completion = completion
        self.rawNonce = nonce
        self.presentationContext = context
        self.controller = controller
        controller.performRequests()
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithAuthorization authorization: ASAuthorization) {
        guard self.controller === controller else { return }
        guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
              let data = credential.identityToken,
              let token = String(data: data, encoding: .utf8), !token.isEmpty,
              let nonce = rawNonce
        else {
            finish(.failure(.invalidCredential))
            return
        }
        // The authorization code is needed to revoke the Apple token when the account is deleted.
        let code = credential.authorizationCode.flatMap { String(data: $0, encoding: .utf8) }
        finish(.success(ProviderCredentialApple(identityToken: token, rawNonce: nonce, authorizationCode: code)))
    }

    func authorizationController(controller: ASAuthorizationController, didCompleteWithError error: Error) {
        guard self.controller === controller else { return }
        if let authorizationError = error as? ASAuthorizationError, authorizationError.code == .canceled {
            finish(.failure(.cancelled))
        } else {
            finish(.failure(.authorizationFailed(error)))
        }
    }

    private func finish(_ result: Result<ProviderCredentialApple, AppleSignInError>) {
        let callback = completion
        completion = nil
        rawNonce = nil
        controller = nil
        presentationContext = nil
        callback?(result)
    }
}

private final class ApplePresentationContext: NSObject, ASAuthorizationControllerPresentationContextProviding {
    private let window: UIWindow

    init(window: UIWindow) {
        self.window = window
    }

    func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        window
    }
}

/// Bridges the native Apple flow to the shared account screen. Kotlin keeps this instance alive.
final class AppleSignInBridgeImpl: NSObject, NativeSignInBridge {
    @MainActor private lazy var appleSignIn = AppleSignIn()

    func request(callback: NativeSignInCallback) {
        Task { @MainActor in
            let window = UIApplication.shared.connectedScenes
                .compactMap { $0 as? UIWindowScene }
                .flatMap(\.windows)
                .first(where: \.isKeyWindow)
            guard let window else {
                callback.onFailure()
                return
            }
            self.appleSignIn.request(in: window) { result in
                switch result {
                case let .success(credential):
                    callback.onSuccess(credential: credential)
                case .failure(.cancelled):
                    callback.onCancelled()
                case .failure:
                    callback.onFailure()
                }
            }
        }
    }
}

/// Revokes the Sign in with Apple token before the account is deleted (App Store requirement).
final class AppleTokenRevokeBridgeImpl: NSObject, AppleTokenRevokeBridge {
    func revoke(authorizationCode: String, callback: AppleTokenRevokeCallback) {
        Auth.auth().revokeToken(withAuthorizationCode: authorizationCode) { error in
            if let error {
                print("Apple token revocation failed: \(error.localizedDescription)")
            }
            callback.onComplete(success: error == nil)
        }
    }
}
