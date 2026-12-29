import SwiftUI

@main
struct GoodnightApp: App {
    init() {
        NotificationManager.shared.bind(store: GoodnightStore.shared)
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(GoodnightStore.shared)
                .environmentObject(NotificationManager.shared)
                .environment(\.locale, Locale(identifier: "zh_CN"))
        }
    }
}
