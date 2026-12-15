import ComposeApp
import FirebaseAppCheck
import FirebaseCore

/// Release builds prove via App Attest that requests come from the genuine app on a genuine device.
final class AppAttestProviderFactory: NSObject, AppCheckProviderFactory {
    func createProvider(with app: FirebaseApp) -> AppCheckProvider? {
        AppAttestProvider(app: app)
    }
}

enum AppCheckSetup {
    static func configure() {
        #if DEBUG
        // Simulator and debug builds: prints a debug token to the Xcode console on first start
        // ("Firebase App Check debug token: …"), which has to be registered in the Firebase console.
        AppCheck.setAppCheckProviderFactory(AppCheckDebugProviderFactory())
        #else
        AppCheck.setAppCheckProviderFactory(AppAttestProviderFactory())
        #endif
    }
}

/// App Check token for the callables, which run over Ktor instead of the Firebase Functions SDK.
final class AppCheckTokenBridgeImpl: NSObject, AppCheckTokenBridge {
    func requestToken(callback: AppCheckTokenCallback) {
        AppCheck.appCheck().token(forcingRefresh: false) { token, _ in
            callback.onToken(token: token?.token)
        }
    }
}
