import ActivityKit
import Foundation

/// 灵动岛 / 锁屏实时活动（ActivityKit）：只在应用前台收到提醒或预览时启动；
/// 应用不在前台时由系统本地通知（带提示音）送达，本地 Live Activity 无法被通知自动拉起。
@MainActor
final class LiveActivityManager {
    static let shared = LiveActivityManager()

    private init() {}

    func start(kind: ReminderKind, title: String, message: String, timeText: String, isPreview: Bool) {
        guard ActivityAuthorizationInfo().areActivitiesEnabled else { return }
        let attributes = ReminderActivityAttributes(
            reminderId: isPreview ? "\(kind.rawValue)-preview" : kind.rawValue
        )
        let state = ReminderActivityAttributes.ContentState(
            kind: kind.rawValue,
            title: title,
            message: message,
            timeText: timeText,
            isPreview: isPreview
        )
        let content = ActivityContent(state: state, staleDate: Date().addingTimeInterval(15 * 60))
        Task {
            await endAll(onlyPreview: isPreview)
            _ = try? await Activity<ReminderActivityAttributes>.request(
                attributes: attributes,
                content: content,
                pushType: nil
            )
        }
    }

    func endPreview() async {
        await endAll(onlyPreview: true)
    }

    func endAll() async {
        for activity in Activity<ReminderActivityAttributes>.activities {
            await activity.end(nil, dismissalPolicy: .immediate)
        }
    }

    private func endAll(onlyPreview: Bool) async {
        for activity in Activity<ReminderActivityAttributes>.activities {
            if onlyPreview && !activity.attributes.reminderId.hasSuffix("-preview") { continue }
            await activity.end(nil, dismissalPolicy: .immediate)
        }
    }
}
