import FirebaseAuth
import FirebaseFirestore
import FirebaseMessaging
import ComposeApp
import Foundation
import UIKit
import UserNotifications

final class AppDelegate: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate, MessagingDelegate {
    private let pushSyncNotificationName = Notification.Name("SyncPushNotificationsToken")
    private var authStateHandle: AuthStateDidChangeListenerHandle?
    private var didSetApnsToken = false

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil,
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        Messaging.messaging().delegate = self

        requestNotificationPermission(application: application)
        authStateHandle = Auth.auth().addStateDidChangeListener { [weak self] _, _ in
            self?.syncCurrentFcmTokenToSession()
        }
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(syncCurrentFcmTokenToSession),
            name: UIApplication.didBecomeActiveNotification,
            object: nil,
        )
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(clearBadgeAndDeliveredNotifications),
            name: UIApplication.didBecomeActiveNotification,
            object: nil,
        )
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(clearBadgeAndDeliveredNotifications),
            name: Notification.Name("ClearDeliveredPushNotifications"),
            object: nil,
        )
        NotificationCenter.default.addObserver(
            self,
            selector: #selector(syncCurrentFcmTokenToSession),
            name: pushSyncNotificationName,
            object: nil,
        )

        syncCurrentFcmTokenToSession()
        return true
    }

    func applicationWillTerminate(_ application: UIApplication) {
        if let authStateHandle {
            Auth.auth().removeStateDidChangeListener(authStateHandle)
        }
        NotificationCenter.default.removeObserver(self)
    }

    func applicationDidBecomeActive(_ application: UIApplication) {
        clearBadgeAndDeliveredNotifications()
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        #if DEBUG
            Messaging.messaging().setAPNSToken(deviceToken, type: .sandbox)
        #else
            Messaging.messaging().setAPNSToken(deviceToken, type: .prod)
        #endif
        didSetApnsToken = true
        print("APNs registration succeeded")
        syncCurrentFcmTokenToSession()
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        print("APNs registration failed: \(error.localizedDescription)")
    }

    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void,
    ) {
        completionHandler(.newData)
    }

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        let maskedTokenPrefix = fcmToken?.prefix(12) ?? "<nil>"
        print("FCM token callback received: \(maskedTokenPrefix)...")
        syncFcmTokenWithOverride(tokenOverride: fcmToken)
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
    ) async -> UNNotificationPresentationOptions {
        return [.banner, .list, .sound]
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
    ) async {
        let payload = response.notification.request.content.userInfo
        let type = payload["type"] as? String
        if type == "team_event_created" {
            guard let teamId = payload["clubId"] as? String,
                  let eventId = payload["eventId"] as? String
            else {
                print("Invalid team calendar notification payload")
                clearBadgeAndDeliveredNotifications()
                return
            }
            await MainActor.run {
                _ = TeamCalendarNotificationNavigation.shared.openEvent(teamId: teamId, eventId: eventId)
            }
        }
        if type == "favorite_match_finished" || type == "favorite_division_changed" {
            guard let clubId = payload["clubId"] as? String,
                  let platform = payload["platform"] as? String,
                  let displayName = payload["displayName"] as? String
            else {
                print("Invalid favorite match notification payload")
                clearBadgeAndDeliveredNotifications()
                return
            }
            await MainActor.run {
                _ = FavoriteMatchNotificationNavigation.shared.openClub(
                    clubId: clubId, platform: platform, displayName: displayName,
                )
            }
        }
        clearBadgeAndDeliveredNotifications()
    }

    @objc
    private func clearBadgeAndDeliveredNotifications() {
        DispatchQueue.main.async {
            UIApplication.shared.applicationIconBadgeNumber = 0
        }

        let center = UNUserNotificationCenter.current()
        center.removeAllDeliveredNotifications()

        if #available(iOS 16.0, *) {
            center.setBadgeCount(0) { error in
                if let error {
                    print("Failed to clear badge with setBadgeCount: \(error.localizedDescription)")
                }
            }
        }
    }

    private func requestNotificationPermission(application: UIApplication) {
        // If permission already exists, APNs registration should run on every launch.
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            guard settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional else {
                return
            }

            DispatchQueue.main.async {
                application.registerForRemoteNotifications()
            }
        }

        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { granted, error in
            if let error {
                print("Notification permission request failed: \(error.localizedDescription)")
                return
            }

            guard granted else {
                print("Notification permission was denied")
                return
            }

            DispatchQueue.main.async {
                application.registerForRemoteNotifications()
            }
        }
    }

    @objc
    private func syncCurrentFcmTokenToSession() {
        syncFcmTokenWithOverride(tokenOverride: nil)
    }

    private func syncFcmTokenWithOverride(tokenOverride: String?) {
        if DemoTeam.shared.isSession { return }
        if let tokenOverride, !tokenOverride.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            let maskedTokenPrefix = tokenOverride.prefix(12)
            print("Persisting provided FCM token: \(maskedTokenPrefix)...")
            persistFcmToken(tokenOverride)
            return
        }

        guard didSetApnsToken else {
            print("Skipping FCM token fetch because APNs token is not set yet")
            return
        }

        Messaging.messaging().token { [weak self] token, error in
            if let error {
                print("Fetching FCM token failed: \(error.localizedDescription)")
                return
            }

            guard let self, let token, !token.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
                return
            }

            let maskedTokenPrefix = token.prefix(12)
            print("Fetched FCM token from Messaging: \(maskedTokenPrefix)...")
            self.persistFcmToken(token)
        }
    }

    private func persistFcmToken(_ token: String) {
        if DemoTeam.shared.isSession { return }
        guard let user = Auth.auth().currentUser, !user.isAnonymous else {
            print("Skipping FCM token sync because no personal account is signed in")
            return
        }
        persistPersonalDeviceToken(token, user: user)
    }

    /// Personal accounts: one document per installation, used for authorized device delivery.
    /// The device id matches the shared Kotlin code so sign-out can revoke it.
    private func persistPersonalDeviceToken(_ token: String, user: FirebaseAuth.User) {
        guard user.isEmailVerified else { return }
        let defaults = UserDefaults.standard
        let deviceId = defaults.string(forKey: "push_device_id") ?? UIDevice.current.identifierForVendor?.uuidString ?? UUID().uuidString
        defaults.set(deviceId, forKey: "push_device_id")
        Firestore.firestore().collection("account_push").document(user.uid)
            .collection("devices").document(deviceId)
            .setData([
                "token": token,
                "platform": "ios",
                "updatedAtMs": Int64(Date().timeIntervalSince1970 * 1000),
            ]) { error in
                if let error {
                    print("Personal device token sync failed: \(error.localizedDescription)")
                }
            }
    }
}
