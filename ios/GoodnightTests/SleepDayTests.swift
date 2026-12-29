import XCTest
@testable import Goodnight

final class SleepDayTests: XCTestCase {
    private var calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = TimeZone(identifier: "Asia/Shanghai")!
        c.locale = Locale(identifier: "zh_CN")
        return c
    }()

    private func date(_ year: Int, _ month: Int, _ day: Int, _ hour: Int, _ minute: Int) -> Date {
        calendar.date(from: DateComponents(year: year, month: month, day: day, hour: hour, minute: minute))!
    }

    func testBeforeBoundaryBelongsToPreviousDay() {
        XCTAssertEqual(SleepDay.key(for: date(2026, 12, 27, 2, 30), calendar: calendar), "2026-12-26")
        XCTAssertEqual(SleepDay.key(for: date(2026, 12, 27, 0, 0), calendar: calendar), "2026-12-26")
        XCTAssertEqual(SleepDay.key(for: date(2026, 12, 27, 3, 59), calendar: calendar), "2026-12-26")
    }

    func testAfterBoundaryBelongsToSameDay() {
        XCTAssertEqual(SleepDay.key(for: date(2026, 12, 27, 4, 0), calendar: calendar), "2026-12-27")
        XCTAssertEqual(SleepDay.key(for: date(2026, 12, 27, 22, 30), calendar: calendar), "2026-12-27")
        XCTAssertEqual(SleepDay.key(for: date(2026, 12, 27, 23, 59), calendar: calendar), "2026-12-27")
    }

    func testKeyAndDateRoundTrip() {
        let parsed = SleepDay.date(fromKey: "2026-12-26", calendar: calendar)
        XCTAssertNotNil(parsed)
        XCTAssertEqual(SleepDay.dayString(parsed!, calendar: calendar), "2026-12-26")
        XCTAssertNil(SleepDay.date(fromKey: "invalid", calendar: calendar))
    }

    func testShiftAcrossMonthAndYear() {
        XCTAssertEqual(SleepDay.shift("2026-12-31", by: 1, calendar: calendar), "2027-01-01")
        XCTAssertEqual(SleepDay.shift("2027-01-01", by: -1, calendar: calendar), "2026-12-31")
        XCTAssertEqual(SleepDay.shift("2026-03-01", by: -1, calendar: calendar), "2026-02-28")
        XCTAssertEqual(SleepDay.shift("2026-12-26", by: 0, calendar: calendar), "2026-12-26")
    }

    func testTimestampBeforeBoundaryMovesToNextCalendarDay() {
        let ts = SleepDay.timestamp(forSleepDay: "2026-12-26", minutes: 30, calendar: calendar)
        XCTAssertNotNil(ts)
        let c = calendar.dateComponents([.year, .month, .day, .hour, .minute], from: ts!)
        XCTAssertEqual(c.year, 2026)
        XCTAssertEqual(c.month, 12)
        XCTAssertEqual(c.day, 27)
        XCTAssertEqual(c.hour, 0)
        XCTAssertEqual(c.minute, 30)
    }

    func testTimestampBoundaryAndEvening() {
        let boundary = SleepDay.timestamp(forSleepDay: "2026-12-26", minutes: 240, calendar: calendar)!
        let cb = calendar.dateComponents([.year, .month, .day, .hour, .minute], from: boundary)
        XCTAssertEqual(cb.day, 26)
        XCTAssertEqual(cb.hour, 4)
        XCTAssertEqual(cb.minute, 0)

        let evening = SleepDay.timestamp(forSleepDay: "2026-12-26", minutes: 1350, calendar: calendar)!
        let ce = calendar.dateComponents([.year, .month, .day, .hour, .minute], from: evening)
        XCTAssertEqual(ce.day, 26)
        XCTAssertEqual(ce.hour, 22)
        XCTAssertEqual(ce.minute, 30)
    }

    func testHmFormatting() {
        XCTAssertEqual(TimeText.hm(minutes: 1350), "22:30")
        XCTAssertEqual(TimeText.hm(minutes: 30), "00:30")
        XCTAssertEqual(TimeText.hm(minutes: 1440 + 5), "00:05")
        XCTAssertEqual(TimeText.hm(minutes: -10), "23:50")
    }
}
