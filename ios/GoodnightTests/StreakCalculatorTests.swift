import XCTest
@testable import Goodnight

final class StreakCalculatorTests: XCTestCase {
    private var calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = TimeZone(identifier: "Asia/Shanghai")!
        return c
    }()

    private func date(_ year: Int, _ month: Int, _ day: Int, _ hour: Int, _ minute: Int) -> Date {
        calendar.date(from: DateComponents(year: year, month: month, day: day, hour: hour, minute: minute))!
    }

    private func record(_ key: String, bed: Bool = true, phone: Bool = false) -> SleepRecord {
        let parts = key.split(separator: "-").compactMap { Int($0) }
        let base = date(parts[0], parts[1], parts[2], 22, 0)
        return SleepRecord(
            sleepDay: key,
            bedTime: bed ? base : nil,
            phoneDownTime: phone ? base.addingTimeInterval(1800) : nil
        )
    }

    func testConsecutiveEndingToday() {
        let records = [
            "2026-12-25": record("2026-12-25"),
            "2026-12-26": record("2026-12-26"),
            "2026-12-27": record("2026-12-27"),
        ]
        XCTAssertEqual(StreakCalculator.currentStreak(today: "2026-12-27", records: records, calendar: calendar), 3)
    }

    func testTodayUncheckedKeepsStreakFromYesterday() {
        let records = [
            "2026-12-25": record("2026-12-25"),
            "2026-12-26": record("2026-12-26"),
        ]
        XCTAssertEqual(StreakCalculator.currentStreak(today: "2026-12-27", records: records, calendar: calendar), 2)
    }

    func testMissingTodayAndYesterdayResetsToZero() {
        let records = [
            "2026-12-25": record("2026-12-25"),
        ]
        XCTAssertEqual(StreakCalculator.currentStreak(today: "2026-12-27", records: records, calendar: calendar), 0)
    }

    func testPhoneOnlyRecordIsNotCounted() {
        let records = [
            "2026-12-26": record("2026-12-26"),
            "2026-12-27": record("2026-12-27", bed: false, phone: true),
        ]
        XCTAssertEqual(StreakCalculator.currentStreak(today: "2026-12-27", records: records, calendar: calendar), 1)
    }

    func testEmptyRecords() {
        XCTAssertEqual(StreakCalculator.currentStreak(today: "2026-12-27", records: [:], calendar: calendar), 0)
    }

    func testStreakAcrossMonthBoundary() {
        let records = [
            "2026-11-30": record("2026-11-30"),
            "2026-12-01": record("2026-12-01"),
        ]
        XCTAssertEqual(StreakCalculator.currentStreak(today: "2026-12-01", records: records, calendar: calendar), 2)
    }
}
