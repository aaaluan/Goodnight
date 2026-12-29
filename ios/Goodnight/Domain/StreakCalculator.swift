import Foundation

enum StreakCalculator {
    /// 连续完成上床打卡的天数：今天未打卡不打断已有连续天数（从昨天开始回溯）。
    static func currentStreak(today: String, records: [String: SleepRecord], calendar: Calendar = .current) -> Int {
        var cursor = today
        if records[today]?.isSuccess != true {
            cursor = SleepDay.shift(today, by: -1, calendar: calendar)
        }
        var count = 0
        while records[cursor]?.isSuccess == true {
            count += 1
            cursor = SleepDay.shift(cursor, by: -1, calendar: calendar)
        }
        return count
    }
}
