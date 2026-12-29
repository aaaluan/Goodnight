import Foundation

enum ReminderKind: String, Codable, CaseIterable, Identifiable {
    case bed
    case phone

    var id: String { rawValue }

    var title: String {
        switch self {
        case .bed: return "上床提醒"
        case .phone: return "放下手机提醒"
        }
    }

    var checkInTitle: String {
        switch self {
        case .bed: return "我已上床"
        case .phone: return "我放下手机了"
        }
    }

    var defaultText: String {
        switch self {
        case .bed: return "该准备上床啦，今晚早点休息。"
        case .phone: return "放下手机吧，给自己一个安静的夜晚。"
        }
    }

    var categoryIdentifier: String {
        switch self {
        case .bed: return "GN_REMINDER_BED"
        case .phone: return "GN_REMINDER_PHONE"
        }
    }

    var audioPrefix: String {
        switch self {
        case .bed: return "bed_audio"
        case .phone: return "phone_audio"
        }
    }
}

struct ReminderContent: Codable, Equatable {
    var text: String = ""
    var audioFileName: String? = nil
    var audioDisplayName: String? = nil
}

enum ThemeMode: String, Codable, CaseIterable, Identifiable {
    case system
    case light
    case dark

    var id: String { rawValue }

    var title: String {
        switch self {
        case .system: return "跟随系统"
        case .light: return "浅色"
        case .dark: return "深色"
        }
    }
}

struct Settings: Codable, Equatable {
    var bedMinutes: Int = 22 * 60 + 30
    var phoneMinutes: Int = 22 * 60 + 45
    var bedEnabled: Bool = false
    var phoneEnabled: Bool = false
    var bedContent: ReminderContent = ReminderContent()
    var phoneContent: ReminderContent = ReminderContent()
    var systemIslandEnabled: Bool = true
    var theme: ThemeMode = .system
    var firstUseDay: String? = nil
}
