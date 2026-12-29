import ActivityKit
import Foundation
import UIKit
import UserNotifications

@MainActor
final class NotificationManager: NSObject, ObservableObject {
    static let shared = NotificationManager()

    @Published var authorizationStatus: UNAuthorizationStatus = .notDetermined
    @Published var liveActivitiesEnabled: Bool = ActivityAuthorizationInfo().areActivitiesEnabled

    private let center = UNUserNotificationCenter.current()
    private weak var store: GoodnightStore?
    private var configured = false

    private enum ActionId {
        static let checkIn = "GN_CHECK_IN"
        static let snooze = "GN_SNOOZE"
        static let dismiss = "GN_DISMISS"
        static let closePreview = "GN_CLOSE_PREVIEW"
    }

    private enum IdPrefix {
        static let bed = "gn.bed."
        static let phone = "gn.phone."
        static let preview = "gn.preview."
        static let snooze = "gn.snooze."
    }

    private let previewCategoryId = "GN_PREVIEW"

    func bind(store: GoodnightStore) {
        self.store = store
        if !configured {
            configured = true
            center.delegate = self
            registerCategories()
        }
        refreshStatus()
        reschedule()
    }

    func refreshStatus() {
        Task {
            let current = await center.notificationSettings()
            self.authorizationStatus = current.authorizationStatus
            self.liveActivitiesEnabled = ActivityAuthorizationInfo().areActivitiesEnabled
        }
    }

    func requestAuthorizationIfNeeded() async {
        let current = await center.notificationSettings()
        if current.authorizationStatus == .notDetermined {
            _ = try? await center.requestAuthorization(options: [.alert, .sound, .badge])
        }
        refreshStatus()
    }

    func openSystemSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) {
            UIApplication.shared.open(url)
        }
    }

    // MARK: - Categories

    private func registerCategories() {
        let bedCategory = UNNotificationCategory(
            identifier: ReminderKind.bed.categoryIdentifier,
            actions: actions(for: .bed),
            intentIdentifiers: [],
            options: []
        )
        let phoneCategory = UNNotificationCategory(
            identifier: ReminderKind.phone.categoryIdentifier,
            actions: actions(for: .phone),
            intentIdentifiers: [],
            options: []
        )
        let previewCategory = UNNotificationCategory(
            identifier: previewCategoryId,
            actions: [
                UNNotificationAction(identifier: ActionId.closePreview, title: "关闭预览", options: []),
            ],
            intentIdentifiers: [],
            options: []
        )
        center.setNotificationCategories([bedCategory, phoneCategory, previewCategory])
    }

    private func actions(for kind: ReminderKind) -> [UNNotificationAction] {
        [
            UNNotificationAction(identifier: ActionId.checkIn, title: kind.checkInTitle, options: []),
            UNNotificationAction(identifier: ActionId.snooze, title: "10 分钟后再提醒", options: []),
            UNNotificationAction(identifier: ActionId.dismiss, title: "关闭提醒", options: []),
        ]
    }

    // MARK: - Scheduling

    private func candidateDayKeys() -> [String] {
        let todayKey = SleepDay.key(for: Date())
        return (-1...15).map { SleepDay.shift(todayKey, by: $0) }
    }

    private func reminderId(kind: ReminderKind, day: String) -> String {
        (kind == .bed ? IdPrefix.bed : IdPrefix.phone) + day
    }

    /// 按「未来 15 个睡眠日」滚动排期：已打卡的当天不再提醒，修改计划 / 打卡 / 改设置后立即重排。
    func reschedule() {
        guard configured, let store else { return }
        let days = candidateDayKeys()
        var toRemove: [String] = []
        for day in days {
            toRemove.append(reminderId(kind: .bed, day: day))
            toRemove.append(reminderId(kind: .phone, day: day))
        }
        center.removePendingNotificationRequests(withIdentifiers: toRemove)

        let now = Date()
        let settings = store.settings
        for day in days {
            let record = store.records[day]
            if settings.bedEnabled, record?.bedTime == nil,
               let fire = SleepDay.reminderDate(forSleepDay: day, minutes: settings.bedMinutes),
               fire > now.addingTimeInterval(20) {
                addReminder(kind: .bed, day: day, fire: fire, content: settings.bedContent)
            }
            if settings.phoneEnabled, record?.phoneDownTime == nil,
               let fire = SleepDay.reminderDate(forSleepDay: day, minutes: settings.phoneMinutes),
               fire > now.addingTimeInterval(20) {
                addReminder(kind: .phone, day: day, fire: fire, content: settings.phoneContent)
            }
        }
    }

    private func addReminder(kind: ReminderKind, day: String, fire: Date, content: ReminderContent) {
        let notification = UNMutableNotificationContent()
        notification.title = kind.title
        let custom = content.text.trimmingCharacters(in: .whitespacesAndNewlines)
        notification.body = custom.isEmpty ? kind.defaultText : custom
        notification.sound = notificationSound(fileName: content.audioFileName)
        notification.categoryIdentifier = kind.categoryIdentifier
        notification.threadIdentifier = "goodnight-reminder"
        notification.interruptionLevel = .timeSensitive
        notification.userInfo = [
            "type": kind.rawValue,
            "sleepDay": day,
            "preview": false,
            "audioFileName": content.audioFileName ?? "",
        ]
        let components = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: fire)
        let trigger = UNCalendarNotificationTrigger(dateMatching: components, repeats: false)
        let request = UNNotificationRequest(identifier: reminderId(kind: kind, day: day), content: notification, trigger: trigger)
        center.add(request, withCompletionHandler: nil)
    }

    private func notificationSound(fileName: String?) -> UNNotificationSound {
        if let fileName, FileManager.default.fileExists(atPath: ReminderMediaStore.url(for: fileName).path) {
            return UNNotificationSound(named: UNNotificationSoundName(rawValue: fileName))
        }
        return .default
    }

    // MARK: - Preview

    /// 预览通知不带声音：声音由应用内 AVAudioPlayer 循环播放（与 Android 静默灵动岛渠道 + 音频一致）。
    func postPreview(kind: ReminderKind, text: String, audioFileName: String?) {
        let identifier = IdPrefix.preview + kind.rawValue
        center.removePendingNotificationRequests(withIdentifiers: [identifier])
        let notification = UNMutableNotificationContent()
        notification.title = "\(kind.title)（预览）"
        let custom = text.trimmingCharacters(in: .whitespacesAndNewlines)
        notification.body = custom.isEmpty ? kind.defaultText : custom
        notification.categoryIdentifier = previewCategoryId
        notification.threadIdentifier = "goodnight-reminder"
        notification.userInfo = ["type": kind.rawValue, "preview": true]
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 1, repeats: false)
        let request = UNNotificationRequest(identifier: identifier, content: notification, trigger: trigger)
        center.add(request, withCompletionHandler: nil)
    }

    func stopPreview(kind: ReminderKind) {
        let identifier = IdPrefix.preview + kind.rawValue
        center.removePendingNotificationRequests(withIdentifiers: [identifier])
        center.removeDeliveredNotifications(withIdentifiers: [identifier])
    }

    func stopAllPreview() {
        for kind in ReminderKind.allCases {
            stopPreview(kind: kind)
        }
    }

    // MARK: - Response handling

    private func scheduleSnooze(kind: ReminderKind, body: String, audioFileName: String?) {
        let identifier = IdPrefix.snooze + kind.rawValue + "." + String(Int(Date().timeIntervalSince1970))
        let notification = UNMutableNotificationContent()
        notification.title = kind.title
        notification.body = body
        notification.sound = notificationSound(fileName: audioFileName)
        notification.categoryIdentifier = kind.categoryIdentifier
        notification.threadIdentifier = "goodnight-reminder"
        notification.interruptionLevel = .timeSensitive
        notification.userInfo = [
            "type": kind.rawValue,
            "preview": false,
            "audioFileName": audioFileName ?? "",
        ]
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 10 * 60, repeats: false)
        let request = UNNotificationRequest(identifier: identifier, content: notification, trigger: trigger)
        center.add(request, withCompletionHandler: nil)
    }

    private func handle(response: UNNotificationResponse) async {
        let notification = response.notification
        let info = notification.request.content.userInfo
        let identifier = notification.request.identifier
        let type = (info["type"] as? String).flatMap(ReminderKind.init(rawValue:))
        let isPreview = info["preview"] as? Bool ?? false
        let action = response.actionIdentifier

        if isPreview {
            center.removeDeliveredNotifications(withIdentifiers: [identifier])
            if action == UNNotificationDefaultActionIdentifier {
                NotificationCenter.default.post(name: .goodnightOpenHome, object: nil)
            }
            return
        }

        switch action {
        case ActionId.checkIn:
            if let type, let store {
                let day = info["sleepDay"] as? String ?? SleepDay.key(for: Date())
                store.setTime(type, date: Date(), for: day)
            }
            center.removeDeliveredNotifications(withIdentifiers: [identifier])
            await LiveActivityManager.shared.endAll()
        case ActionId.snooze:
            center.removeDeliveredNotifications(withIdentifiers: [identifier])
            if let type {
                let rawName = info["audioFileName"] as? String ?? ""
                scheduleSnooze(
                    kind: type,
                    body: notification.request.content.body,
                    audioFileName: rawName.isEmpty ? nil : rawName
                )
            }
            await LiveActivityManager.shared.endAll()
        case ActionId.dismiss:
            center.removeDeliveredNotifications(withIdentifiers: [identifier])
            await LiveActivityManager.shared.endAll()
        default:
            center.removeDeliveredNotifications(withIdentifiers: [identifier])
            await LiveActivityManager.shared.endAll()
            NotificationCenter.default.post(name: .goodnightOpenHome, object: nil)
        }
    }

    private func handleForeground(notification: UNNotification) {
        let info = notification.request.content.userInfo
        let isPreview = info["preview"] as? Bool ?? false
        guard !isPreview,
              let type = (info["type"] as? String).flatMap(ReminderKind.init(rawValue:)),
              let store, store.settings.systemIslandEnabled else { return }
        LiveActivityManager.shared.start(
            kind: type,
            title: type.title,
            message: notification.request.content.body,
            timeText: TimeText.hm(Date()),
            isPreview: false
        )
    }
}

extension NotificationManager: UNUserNotificationCenterDelegate {
    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        Task { @MainActor in
            self.handleForeground(notification: notification)
            completionHandler([.banner, .list, .sound])
        }
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        Task { @MainActor in
            await self.handle(response: response)
            completionHandler()
        }
    }
}

extension Notification.Name {
    static let goodnightOpenHome = Notification.Name("goodnightOpenHome")
}
