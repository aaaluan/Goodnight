import Foundation

/// 睡眠日从 04:00 到次日 04:00，凌晨 04:00 前的打卡计入前一天。
enum SleepDay {
    static let boundaryHour = 4

    static func key(for date: Date, calendar: Calendar = .current) -> String {
        let shifted = calendar.date(byAdding: .hour, value: -boundaryHour, to: date) ?? date
        return dayString(shifted, calendar: calendar)
    }

    static func dayString(_ date: Date, calendar: Calendar = .current) -> String {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }

    static func date(fromKey key: String, calendar: Calendar = .current) -> Date? {
        let parts = key.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2], hour: 12))
    }

    static func shift(_ key: String, by days: Int, calendar: Calendar = .current) -> String {
        guard let base = date(fromKey: key, calendar: calendar) else { return key }
        let next = calendar.date(byAdding: .day, value: days, to: base) ?? base
        return dayString(next, calendar: calendar)
    }

    /// 把「睡眠日 + 当天分钟数」换算成真实时间点；04:00 前的分钟数落在睡眠日的次日。
    static func timestamp(forSleepDay key: String, minutes: Int, calendar: Calendar = .current) -> Date? {
        guard let base = date(fromKey: key, calendar: calendar) else { return nil }
        let dayShift = minutes < boundaryHour * 60 ? 1 : 0
        guard let day = calendar.date(byAdding: .day, value: dayShift, to: base) else { return nil }
        let comps = calendar.dateComponents([.year, .month, .day], from: day)
        guard let start = calendar.date(from: comps) else { return nil }
        return calendar.date(byAdding: .minute, value: minutes, to: start)
    }

    static func reminderDate(forSleepDay key: String, minutes: Int, calendar: Calendar = .current) -> Date? {
        timestamp(forSleepDay: key, minutes: minutes, calendar: calendar)
    }
}

enum TimeText {
    private static let hmFormatter: DateFormatter = {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "zh_CN")
        formatter.dateFormat = "HH:mm"
        return formatter
    }()

    private static let weekdays = ["周日", "周一", "周二", "周三", "周四", "周五", "周六"]

    static func hm(_ date: Date) -> String {
        hmFormatter.string(from: date)
    }

    static func hm(minutes: Int) -> String {
        let m = ((minutes % 1440) + 1440) % 1440
        return String(format: "%02d:%02d", m / 60, m % 60)
    }

    static func minutesOfDay(_ date: Date, calendar: Calendar = .current) -> Int {
        let c = calendar.dateComponents([.hour, .minute], from: date)
        return (c.hour ?? 0) * 60 + (c.minute ?? 0)
    }

    static func greeting(for date: Date, calendar: Calendar = .current) -> String {
        let hour = calendar.component(.hour, from: date)
        switch hour {
        case 5..<11: return "早上好"
        case 11..<13: return "中午好"
        case 13..<18: return "下午好"
        case 18..<23: return "晚上好"
        default: return "夜深了"
        }
    }

    static func intervalText(_ minutes: Int?) -> String {
        guard let minutes else { return "--" }
        let hours = minutes / 60
        let mins = minutes % 60
        if hours > 0 && mins > 0 { return "\(hours) 小时 \(mins) 分钟" }
        if hours > 0 { return "\(hours) 小时" }
        return "\(mins) 分钟"
    }

    static func dateHeader(_ date: Date, calendar: Calendar = .current) -> String {
        let c = calendar.dateComponents([.month, .day, .weekday], from: date)
        let weekday = c.weekday.flatMap { (1...7).contains($0) ? weekdays[$0 - 1] : nil } ?? ""
        return "\(c.month ?? 1)月\(c.day ?? 1)日 · \(weekday)"
    }

    static func fullDay(_ dayKey: String, calendar: Calendar = .current) -> String {
        guard let date = SleepDay.date(fromKey: dayKey, calendar: calendar) else { return dayKey }
        let c = calendar.dateComponents([.month, .day, .weekday], from: date)
        let weekday = c.weekday.flatMap { (1...7).contains($0) ? weekdays[$0 - 1] : nil } ?? ""
        return "\(c.month ?? 1)月\(c.day ?? 1)日 \(weekday)"
    }
}
