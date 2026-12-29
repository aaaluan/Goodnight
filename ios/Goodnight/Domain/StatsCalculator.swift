import Foundation

struct DayStat: Equatable {
    let date: Date
    let bedMinutes: Int?
    let phoneMinutes: Int?
    let intervalMinutes: Int?
    let success: Bool
    let isFuture: Bool
}

struct WeeklyStats: Equatable {
    let weekStart: Date
    let weekEnd: Date
    let successDays: Int
    let avgBedMinutes: Int?
    let avgPhoneMinutes: Int?
    let avgIntervalMinutes: Int?
    let days: [DayStat]
}

enum StatsCalculator {
    private static let noonMinutes = 12 * 60
    private static let dayMinutes = 24 * 60

    /// 把钟面分钟映射到连续的傍晚→深夜轴：中午之前的时刻视为午夜之后（00:10 → 1450），
    /// 这样 22:30 与 00:30 的平均会落在 23:30。
    static func normalizeClockMinutes(_ minutesOfDay: Int) -> Int {
        minutesOfDay < noonMinutes ? minutesOfDay + dayMinutes : minutesOfDay
    }

    static func formatNormalized(_ minutes: Int) -> String {
        let m = ((minutes % dayMinutes) + dayMinutes) % dayMinutes
        return String(format: "%02d:%02d", m / 60, m % 60)
    }

    static func minutesOfDay(_ date: Date, calendar: Calendar = .current) -> Int {
        let c = calendar.dateComponents([.hour, .minute], from: date)
        return (c.hour ?? 0) * 60 + (c.minute ?? 0)
    }

    static func weekStart(for date: Date, calendar: Calendar = .current) -> Date {
        let start = calendar.startOfDay(for: date)
        let weekday = calendar.component(.weekday, from: start)
        let offset = (weekday + 5) % 7
        return calendar.date(byAdding: .day, value: -offset, to: start) ?? start
    }

    static func compute(records: [String: SleepRecord], today: Date, calendar: Calendar = .current) -> WeeklyStats {
        let todayStart = calendar.startOfDay(for: today)
        let start = weekStart(for: today, calendar: calendar)
        let end = calendar.date(byAdding: .day, value: 6, to: start) ?? start

        var days: [DayStat] = []
        for offset in 0..<7 {
            let date = calendar.date(byAdding: .day, value: offset, to: start) ?? start
            let key = SleepDay.dayString(date, calendar: calendar)
            let isFuture = date > todayStart
            guard !isFuture, let record = records[key] else {
                days.append(
                    DayStat(
                        date: date,
                        bedMinutes: nil,
                        phoneMinutes: nil,
                        intervalMinutes: nil,
                        success: false,
                        isFuture: isFuture
                    )
                )
                continue
            }
            let bed = record.bedTime.map { normalizeClockMinutes(minutesOfDay($0, calendar: calendar)) }
            let phone = record.phoneDownTime.map { normalizeClockMinutes(minutesOfDay($0, calendar: calendar)) }
            var interval: Int? = nil
            if let bedTime = record.bedTime, let phoneTime = record.phoneDownTime {
                interval = max(0, Int(phoneTime.timeIntervalSince(bedTime) / 60))
            }
            days.append(
                DayStat(
                    date: date,
                    bedMinutes: bed,
                    phoneMinutes: phone,
                    intervalMinutes: interval,
                    success: record.isSuccess,
                    isFuture: false
                )
            )
        }

        let elapsed = days.filter { !$0.isFuture }
        return WeeklyStats(
            weekStart: start,
            weekEnd: end,
            successDays: elapsed.filter { $0.success }.count,
            avgBedMinutes: average(elapsed.compactMap { $0.bedMinutes }),
            avgPhoneMinutes: average(elapsed.compactMap { $0.phoneMinutes }),
            avgIntervalMinutes: average(elapsed.compactMap { $0.intervalMinutes }),
            days: days
        )
    }

    private static func average(_ values: [Int]) -> Int? {
        guard !values.isEmpty else { return nil }
        let sum = values.reduce(0, +)
        return Int((Double(sum) / Double(values.count)).rounded())
    }
}
