import Foundation
import KMPLib
import UIKit
import UserNotifications

class NotificationManagerImpl: NSObject, NotificationManager, UNUserNotificationCenterDelegate {

    private let center = UNUserNotificationCenter.current()
    private var foregroundObserver: NSObjectProtocol?
    private let canPostNotificationsFlow =
        NotificationPermissionStateKt.createMutableStateFlow(value: KotlinBoolean(bool: false))

    var canPostNotifications: Kotlinx_coroutines_coreStateFlow {
        canPostNotificationsFlow
    }

    override init() {
        super.init()
        center.delegate = self
        Task {
            await refreshCanPostNotifications()
        }
        foregroundObserver = NotificationCenter.default.addObserver(
            forName: UIApplication.willEnterForegroundNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            Task {
                await self?.refreshCanPostNotifications()
                try await ProgressNotificationSchedulerKt.rescheduleProgressNotifications()
            }
        }
    }

    deinit {
        if let foregroundObserver {
            NotificationCenter.default.removeObserver(foregroundObserver)
        }
    }

    func schedule(request: NotificationRequest) async throws {
        let content = UNMutableNotificationContent()
        content.title = request.title
        content.body = request.body
        content.sound = .default
        content.threadIdentifier = request.habitId
        content.userInfo = ["habitId": request.habitId]

        let components = NSDateComponents()
        components.year = Int(request.dateTime.year)
        components.month = Int(request.dateTime.month.ordinal) + 1
        components.day = Int(request.dateTime.day)
        components.hour = Int(request.dateTime.hour)
        components.minute = Int(request.dateTime.minute)
        components.second = 0

        let trigger = UNCalendarNotificationTrigger(
            dateMatching: components as DateComponents,
            repeats: false
        )
        let notificationRequest = UNNotificationRequest(
            identifier: String(request.notificationId),
            content: content,
            trigger: trigger
        )
        try await center.add(notificationRequest)
    }

    func cancel(ids: [KotlinInt]) async throws {
        center.removeAllPendingNotificationRequests()
    }

    func cancelDelivered(ids: [KotlinInt]) async throws {
        center.removeDeliveredNotifications(
            withIdentifiers: ids.map { String($0.intValue) }
        )
    }

    func askPostNotifications() async throws {
        let settings = await center.notificationSettings()
        if settings.authorizationStatus == .notDetermined {
            _ = try await center.requestAuthorization(options: [.alert, .sound])
        }
        await refreshCanPostNotifications()
    }

    func openNotificationSettings() async throws {
        guard let url = URL(string: UIApplication.openNotificationSettingsURLString) else { return }
        _ = await UIApplication.shared.open(url)
        await refreshCanPostNotifications()
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if let habitId = response.notification.request.content.userInfo["habitId"] as? String {
            NotificationTapHandlerKt.handleNotificationTap(habitId: habitId)
        }
        completionHandler()
    }

    private func refreshCanPostNotifications() async {
        let status = await center.notificationSettings().authorizationStatus
        canPostNotificationsFlow.setValue(KotlinBoolean(bool: status == .authorized))
    }
}
