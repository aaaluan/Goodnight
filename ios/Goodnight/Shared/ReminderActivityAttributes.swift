import ActivityKit
import Foundation

/// 与 Widget 扩展共享的实时活动（灵动岛）数据结构，两个 target 都编译本文件。
struct ReminderActivityAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        var kind: String
        var title: String
        var message: String
        var timeText: String
        var isPreview: Bool
    }

    var reminderId: String
}
