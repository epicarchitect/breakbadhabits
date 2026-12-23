import SwiftUI
import KMPLib

@main
struct BreakBadHabitsApp: App {

    init() {
        IosAppInitializer().initialize(notificationManager: NotificationManagerImpl())
    }

    var body: some Scene {
        WindowGroup {
            AppView()
                .ignoresSafeArea()
                .preferredColorScheme(.dark)
                .hidesWhenInactive()
        }
    }
}
