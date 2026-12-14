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
        guard let user = Auth.auth().currentUser, user.isAnonymous else {
            print("Skipping legacy FCM token sync because there is no anonymous Firebase user")
            return
        }
        let userId = user.uid

        LegacyPushTokenCoordinator.shared.synchronize(userId: userId) { completion in
            self.persistFcmToken(token, userId: userId) {
                _ = completion()
            }
        }
    }

    private func persistFcmToken(_ token: String, userId: String, completion: @escaping () -> Void) {
        if DemoTeam.shared.isSession {
            completion()
            return
        }
        let sessionRef = Firestore.firestore().collection("app_sessions").document(userId)
        sessionRef.getDocument { snapshot, error in
            if DemoTeam.shared.isSession {
                completion()
                return
            }
            guard let currentUser = Auth.auth().currentUser,
                  currentUser.isAnonymous, currentUser.uid == userId
            else {
                print("Skipping legacy FCM token sync because the Firebase session changed")
                completion()
                return
            }
            if let error {
                print("Loading app session for FCM sync failed: \(error.localizedDescription)")
                completion()
                return
            }

            guard let snapshot, snapshot.exists else {
                print("Skipping FCM token sync because app_sessions/\(userId) does not exist")
                completion()
                return
            }

            let clubId = (snapshot.data()?["clubId"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            let topic = self.topicNameForClub(clubId)

            sessionRef.setData(
                [
                    "fcmToken": token,
                    "platform": "ios",
                    "fcmTokenUpdatedAt": Int(Date().timeIntervalSince1970 * 1000),
                ],
                merge: true,
            ) { error in
                if let error {
                    print("Persisting FCM token failed: \(error.localizedDescription)")
                    completion()
                    return
                }

                guard !DemoTeam.shared.isSession,
                      let currentUser = Auth.auth().currentUser,
                      currentUser.isAnonymous, currentUser.uid == userId
                else {
                    print("Skipping legacy topic subscription because the Firebase session changed")
                    completion()
                    return
                }
                let maskedTokenPrefix = token.prefix(12)
                print("Persisted iOS FCM token to session: \(maskedTokenPrefix)...")

                guard !topic.isEmpty else {
                    print("Skipping local iOS topic subscribe because clubId is empty")
                    completion()
                    return
                }

                Messaging.messaging().subscribe(toTopic: topic) { subscribeError in
                    defer { completion() }
                    if let subscribeError {
                        print("Local iOS topic subscribe failed for \(topic): \(subscribeError.localizedDescription)")
                        return
                    }
                    print("Local iOS topic subscribe succeeded for \(topic)")
                }
            }
        }
    }

    private func topicNameForClub(_ clubId: String) -> String {
        let normalized = clubId.lowercased().replacingOccurrences(
            of: "[^a-z0-9_-]",
            with: "_",
            options: .regularExpression,
        )
        return normalized.isEmpty ? "" : "team_\(normalized)"
    }
}
