import XCTest
@testable import Goodnight

final class StatsCalculatorTests: XCTestCase {
    private var calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = TimeZone(identifier: "Asia/Shanghai")!
        c.locale = Locale(identifier: "zh_CN")
        return c
    }()

    private func date(_ year: Int, _ month: Int, _ day: Int, _ hour: Int, _ minute: Int) -> Date {
        calendar.date(from: DateComponents(year: year, month: month, day: day, hour: hour, minute: minute))!
    }

    private func dayString(_ year: Int, _ month: Int, _ day: Int) -> String {
        String(format: "%04d-%02d-%02d", year, month, day)
    }

    func testWeekStartIsMonday() {
        // 2026-12-27 是周日，应回溯到 2026-12-21（周一）
        let sunday = date(2026, 12, 27, 10, 0)
        XCTAssertEqual(SleepDay.dayString(StatsCalculator.weekStart(for: sunday, calendar: calendar), calendar: calendar), "2026-12-21")
        // 周一当天即为周起点
        let monday = date(2026, 12, 21, 10, 0)
        XCTAssertEqual(SleepDay.dayString(StatsCalculator.weekStart(for: monday, calendar: calendar), calendar: calendar), "2026-12-21")
        // 跨年：2027-01-01 是周五，周起点为 2026-12-28
        let newYear = date(2027, 1, 1, 8, 0)
        XCTAssertEqual(SleepDay.dayString(StatsCalculator.weekStart(for: newYear, calendar: calendar), calendar: calendar), "2026-12-28")
    }

    func testNormalizeClockMinutes() {
        XCTAssertEqual(StatsCalculator.normalizeClockMinutes(30), 1470)
        XCTAssertEqual(StatsCalculator.normalizeClockMinutes(0), 1440)
        XCTAssertEqual(StatsCalculator.normalizeClockMinutes(719), 2159)
        XCTAssertEqual(StatsCalculator.normalizeClockMinutes(720), 720)
        XCTAssertEqual(StatsCalculator.normalizeClockMinutes(1350), 1350)
    }

    func testFormatNormalized() {
        XCTAssertEqual(StatsCalculator.formatNormalized(1470), "00:30")
        XCTAssertEqual(StatsCalculator.formatNormalized(1410), "23:30")
        XCTAssertEqual(StatsCalculator.formatNormalized(1425), "23:45")
        XCTAssertEqual(StatsCalculator.formatNormalized(1455), "00:15")
        XCTAssertEqual(StatsCalculator.formatNormalized(1440), "00:00")
    }

    func testWeeklyComputeSkipsFutureAndPartialDays() {
        // today = 2026-12-24（周四），本周一 = 2026-12-21，周内日期 21...27
        let today = date(2026, 12, 24, 9, 0)
        let records: [String: SleepRecord] = [
            // 周一：23:00 上床，23:30 放下手机
            "2026-12-21": SleepRecord(
                sleepDay: "2026-12-21",
                bedTime: date(2026, 12, 21, 23, 0),
                phoneDownTime: date(2026, 12, 21, 23, 30)
            ),
            // 周二：凌晨 00:30 上床，01:00 放下手机（落在周三日期上）
            "2026-12-22": SleepRecord(
                sleepDay: "2026-12-22",
                bedTime: date(2026, 12, 23, 0, 30),
                phoneDownTime: date(2026, 12, 23, 1, 0)
            ),
            // 周三：只记录放下手机
            "2026-12-23": SleepRecord(
                sleepDay: "2026-12-23",
                bedTime: nil,
                phoneDownTime: date(2026, 12, 23, 22, 50)
            ),
            // 周五：未来日期，应被忽略
            "2026-12-25": SleepRecord(
                sleepDay: "2026-12-25",
                bedTime: date(2026, 12, 25, 22, 0),
                phoneDownTime: date(2026, 12, 25, 22, 10)
            ),
        ]

        let stats = StatsCalculator.compute(records: records, today: today, calendar: calendar)

        XCTAssertEqual(SleepDay.dayString(stats.weekStart, calendar: calendar), "2026-12-21")
        XCTAssertEqual(SleepDay.dayString(stats.weekEnd, calendar: calendar), "2026-12-27")
        XCTAssertEqual(stats.days.count, 7)
        XCTAssertEqual(stats.successDays, 2)
        XCTAssertEqual(stats.avgBedMinutes, 1425)
        // 手机均值含周三只记手机的日子：(1410 + 1500 + 1370) / 3 = 1426.67 → 1427
        XCTAssertEqual(stats.avgPhoneMinutes, 1427)
        XCTAssertEqual(stats.avgIntervalMinutes, 30)

        let wednesday = stats.days[2]
        XCTAssertFalse(wednesday.success)
        XCTAssertNil(wednesday.bedMinutes)
        XCTAssertEqual(wednesday.phoneMinutes, 1370)
        XCTAssertNil(wednesday.intervalMinutes)

        let friday = stats.days[4]
        XCTAssertTrue(friday.isFuture)
        XCTAssertFalse(friday.success)
        XCTAssertNil(friday.bedMinutes)
        XCTAssertNil(friday.phoneMinutes)
        XCTAssertNil(friday.intervalMinutes)
    }

    func testEmptyRecordsProduceNilAverages() {
        let today = date(2026, 12, 24, 9, 0)
        let stats = StatsCalculator.compute(records: [:], today: today, calendar: calendar)
        XCTAssertEqual(stats.successDays, 0)
        XCTAssertNil(stats.avgBedMinutes)
        XCTAssertNil(stats.avgPhoneMinutes)
        XCTAssertNil(stats.avgIntervalMinutes)
        XCTAssertEqual(stats.days.filter { $0.isFuture }.count, 3)
    }

    func testIntervalNeverNegative() {
        let today = date(2026, 12, 24, 9, 0)
        let records: [String: SleepRecord] = [
            "2026-12-24": SleepRecord(
                sleepDay: "2026-12-24",
                bedTime: date(2026, 12, 24, 23, 0),
                phoneDownTime: date(2026, 12, 24, 22, 30)
            )
        ]
        let stats = StatsCalculator.compute(records: records, today: today, calendar: calendar)
        XCTAssertEqual(stats.successDays, 1)
        XCTAssertEqual(stats.days[3].intervalMinutes, 0)
    }
}
