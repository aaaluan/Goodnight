import XCTest
@testable import Goodnight

final class ChineseCalendarTests: XCTestCase {

    private func festivals(of year: Int) -> [String] {
        var result: [String] = []
        for month in 1...12 {
            let items = ChineseCalendar.occasionsInMonth(year: year, month: month)
            for item in items where item.occasion.kind == .festival {
                result.append("\(month)-\(item.day) \(item.occasion.key)")
            }
        }
        return result
    }

    private func terms(of year: Int) -> [String] {
        var result: [String] = []
        for month in 1...12 {
            let items = ChineseCalendar.occasionsInMonth(year: year, month: month)
            for item in items where item.occasion.kind == .solarTerm {
                result.append("\(month)-\(item.day) \(item.occasion.name)")
            }
        }
        return result
    }

    func testLunarConversionMatchesKnownAnchors() {
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 1900, month: 1, day: 31), LunarDate(year: 1900, month: 1, day: 1, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2026, month: 2, day: 17), LunarDate(year: 2026, month: 1, day: 1, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2026, month: 2, day: 4), LunarDate(year: 2025, month: 12, day: 17, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2026, month: 2, day: 18), LunarDate(year: 2026, month: 1, day: 2, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2026, month: 3, day: 20), LunarDate(year: 2026, month: 2, day: 2, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2026, month: 9, day: 23), LunarDate(year: 2026, month: 8, day: 13, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2026, month: 12, day: 22), LunarDate(year: 2026, month: 11, day: 14, isLeapMonth: false))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2025, month: 7, day: 25), LunarDate(year: 2025, month: 6, day: 1, isLeapMonth: true))
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2027, month: 1, day: 20), LunarDate(year: 2026, month: 12, day: 13, isLeapMonth: false))
    }

    func testLunarConversionRejectsDatesOutsideSupportedRange() {
        XCTAssertNil(ChineseCalendar.lunarOf(year: 1900, month: 1, day: 30))
        XCTAssertNil(ChineseCalendar.lunarOf(year: 2101, month: 1, day: 1))
        XCTAssertNotNil(ChineseCalendar.lunarOf(year: 2100, month: 12, day: 31))
    }

    func testLunarFestivalsMatchPublishedDates() {
        XCTAssertEqual(festivals(of: 2024), [
            "1-18 腊八", "2-9 除夕", "2-10 春节", "2-24 元宵", "3-11 龙抬头",
            "6-10 端午", "8-10 七夕", "9-17 中秋", "10-11 重阳",
        ])
        XCTAssertEqual(festivals(of: 2025), [
            "1-7 腊八", "1-28 除夕", "1-29 春节", "2-12 元宵", "3-1 龙抬头",
            "5-31 端午", "8-29 七夕", "10-6 中秋", "10-29 重阳",
        ])
        XCTAssertEqual(festivals(of: 2026), [
            "1-26 腊八", "2-16 除夕", "2-17 春节", "3-3 元宵", "3-20 龙抬头",
            "6-19 端午", "8-19 七夕", "9-25 中秋", "10-18 重阳",
        ])
        XCTAssertEqual(festivals(of: 2027), [
            "1-15 腊八", "2-5 除夕", "2-6 春节", "2-20 元宵", "3-9 龙抬头",
            "6-9 端午", "8-8 七夕", "9-15 中秋", "10-8 重阳",
        ])
    }

    func testNewYearsEveFollowsTheLengthOfTheTwelfthMonth() {
        XCTAssertEqual(ChineseCalendar.festivalOf(year: 2026, month: 2, day: 16)?.key, "除夕")
        XCTAssertNil(ChineseCalendar.festivalOf(year: 2026, month: 2, day: 15))
        XCTAssertEqual(ChineseCalendar.festivalOf(year: 2025, month: 1, day: 28)?.key, "除夕")
        XCTAssertNil(ChineseCalendar.festivalOf(year: 2025, month: 1, day: 27))
        XCTAssertEqual(ChineseCalendar.festivalOf(year: 2024, month: 2, day: 9)?.key, "除夕")
        XCTAssertEqual(ChineseCalendar.festivalOf(year: 2024, month: 2, day: 10)?.key, "春节")
    }

    func testLeapMonthsNeverCountAsFestivals() {
        // 2025 闰六月初一
        XCTAssertNil(ChineseCalendar.festivalOf(year: 2025, month: 7, day: 25))
        XCTAssertTrue(ChineseCalendar.occasionsOf(year: 2025, month: 7, day: 25).isEmpty)
        // 2023 闰二月初二不是龙抬头
        XCTAssertEqual(ChineseCalendar.lunarOf(year: 2023, month: 3, day: 23), LunarDate(year: 2023, month: 2, day: 2, isLeapMonth: true))
        XCTAssertNil(ChineseCalendar.festivalOf(year: 2023, month: 3, day: 23))
    }

    func testSolarTermsMatchPublishedTables() {
        XCTAssertEqual(terms(of: 2000), [
            "1-6 小寒", "1-21 大寒", "2-4 立春", "2-19 雨水",
            "3-5 惊蛰", "3-20 春分", "4-4 清明", "4-20 谷雨",
            "5-5 立夏", "5-21 小满", "6-5 芒种", "6-21 夏至",
            "7-7 小暑", "7-22 大暑", "8-7 立秋", "8-23 处暑",
            "9-7 白露", "9-23 秋分", "10-8 寒露", "10-23 霜降",
            "11-7 立冬", "11-22 小雪", "12-7 大雪", "12-21 冬至",
        ])
        XCTAssertEqual(terms(of: 2024), [
            "1-6 小寒", "1-20 大寒", "2-4 立春", "2-19 雨水",
            "3-5 惊蛰", "3-20 春分", "4-4 清明", "4-19 谷雨",
            "5-5 立夏", "5-20 小满", "6-5 芒种", "6-21 夏至",
            "7-6 小暑", "7-22 大暑", "8-7 立秋", "8-22 处暑",
            "9-7 白露", "9-22 秋分", "10-8 寒露", "10-23 霜降",
            "11-7 立冬", "11-22 小雪", "12-6 大雪", "12-21 冬至",
        ])
        XCTAssertEqual(terms(of: 2025), [
            "1-5 小寒", "1-20 大寒", "2-3 立春", "2-18 雨水",
            "3-5 惊蛰", "3-20 春分", "4-4 清明", "4-20 谷雨",
            "5-5 立夏", "5-21 小满", "6-5 芒种", "6-21 夏至",
            "7-7 小暑", "7-22 大暑", "8-7 立秋", "8-23 处暑",
            "9-7 白露", "9-23 秋分", "10-8 寒露", "10-23 霜降",
            "11-7 立冬", "11-22 小雪", "12-7 大雪", "12-21 冬至",
        ])
        XCTAssertEqual(terms(of: 2026), [
            "1-5 小寒", "1-20 大寒", "2-4 立春", "2-18 雨水",
            "3-5 惊蛰", "3-20 春分", "4-5 清明", "4-20 谷雨",
            "5-5 立夏", "5-21 小满", "6-5 芒种", "6-21 夏至",
            "7-7 小暑", "7-23 大暑", "8-7 立秋", "8-23 处暑",
            "9-7 白露", "9-23 秋分", "10-8 寒露", "10-23 霜降",
            "11-7 立冬", "11-22 小雪", "12-7 大雪", "12-22 冬至",
        ])
        XCTAssertEqual(terms(of: 2027), [
            "1-5 小寒", "1-20 大寒", "2-4 立春", "2-19 雨水",
            "3-6 惊蛰", "3-21 春分", "4-5 清明", "4-20 谷雨",
            "5-6 立夏", "5-21 小满", "6-6 芒种", "6-21 夏至",
            "7-7 小暑", "7-23 大暑", "8-8 立秋", "8-23 处暑",
            "9-8 白露", "9-23 秋分", "10-8 寒露", "10-23 霜降",
            "11-7 立冬", "11-22 小雪", "12-7 大雪", "12-22 冬至",
        ])
    }

    func testPublishedExceptionYearsAreHonoured() {
        XCTAssertEqual(ChineseCalendar.solarTermOf(year: 2002, month: 8, day: 8)?.key, "立秋")
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2002, month: 8, day: 7))
        XCTAssertEqual(ChineseCalendar.solarTermOf(year: 2008, month: 5, day: 21)?.key, "小满")
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2008, month: 5, day: 20))
        XCTAssertEqual(ChineseCalendar.solarTermOf(year: 2016, month: 7, day: 7)?.key, "小暑")
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2016, month: 7, day: 6))
        XCTAssertEqual(ChineseCalendar.solarTermOf(year: 2021, month: 12, day: 21)?.key, "冬至")
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2021, month: 12, day: 22))
        XCTAssertEqual(ChineseCalendar.solarTermOf(year: 2026, month: 2, day: 18)?.key, "雨水")
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2026, month: 2, day: 19))
        XCTAssertEqual(ChineseCalendar.solarTermOf(year: 2082, month: 1, day: 20)?.key, "大寒")
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2082, month: 1, day: 21))
    }

    func testEveryYearFrom2000To2099HasAll24TermsInOrder() {
        for year in 2000...2099 {
            var previous = Int.min
            for index in 0..<24 {
                guard let term = ChineseCalendar.solarTermDate(year: year, index: index) else {
                    XCTFail("missing \(year)/\(index)")
                    continue
                }
                let value = term.month * 100 + term.day
                XCTAssertGreaterThan(value, previous, "\(year) term \(index) out of order")
                XCTAssertEqual(term.month, index / 2 + 1)
                previous = value
            }
        }
        XCTAssertNil(ChineseCalendar.solarTermDate(year: 1999, index: 0))
        XCTAssertNil(ChineseCalendar.solarTermDate(year: 2100, index: 0))
        XCTAssertNil(ChineseCalendar.solarTermDate(year: 2026, index: 24))
        XCTAssertNil(ChineseCalendar.solarTermDate(year: 2026, index: -1))
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 1999, month: 12, day: 22))
        XCTAssertNil(ChineseCalendar.solarTermOf(year: 2100, month: 1, day: 5))
    }

    func testCombinedFestivalAndTermDaysListFestivalFirst() {
        XCTAssertEqual(ChineseCalendar.occasionsOf(year: 2026, month: 3, day: 20).map(\.key), ["龙抬头", "春分"])
        XCTAssertEqual(ChineseCalendar.occasionsOf(year: 2027, month: 8, day: 8).map(\.key), ["七夕", "立秋"])
        XCTAssertTrue(ChineseCalendar.occasionsOf(year: 2026, month: 12, day: 29).isEmpty)
    }

    func testMonthOccasionsAreSortedAndIncludeBothKinds() {
        func entries(_ year: Int, _ month: Int) -> [String] {
            ChineseCalendar.occasionsInMonth(year: year, month: month)
                .map { "\(month)-\($0.day) \($0.occasion.key)" }
        }
        XCTAssertEqual(entries(2026, 2), ["2-4 立春", "2-16 除夕", "2-17 春节", "2-18 雨水"])
        XCTAssertEqual(entries(2026, 3), ["3-3 元宵", "3-5 惊蛰", "3-20 龙抬头", "3-20 春分"])
        XCTAssertEqual(entries(2026, 12), ["12-7 大雪", "12-22 冬至"])
    }

    func testOccasionsCarryDisplayNamesAndKinds() {
        let lantern = ChineseCalendar.festivalOf(year: 2026, month: 3, day: 3)
        XCTAssertEqual(lantern?.key, "元宵")
        XCTAssertEqual(lantern?.name, "元宵节")
        XCTAssertEqual(lantern?.shortName, "元宵")
        XCTAssertEqual(lantern?.kind, .festival)

        let doubleNinth = ChineseCalendar.festivalOf(year: 2026, month: 10, day: 18)
        XCTAssertEqual(doubleNinth?.name, "重阳节")
        XCTAssertEqual(doubleNinth?.shortName, "重阳")

        let qingming = ChineseCalendar.solarTermOf(year: 2026, month: 4, day: 5)
        XCTAssertEqual(qingming?.key, "清明")
        XCTAssertEqual(qingming?.name, "清明")
        XCTAssertEqual(qingming?.kind, .solarTerm)

        XCTAssertEqual(
            ChineseCalendar.festivalKeys,
            ["春节", "元宵", "龙抬头", "端午", "七夕", "中秋", "重阳", "腊八", "除夕"]
        )
        XCTAssertEqual(ChineseCalendar.solarTermNames.count, 24)
    }

    func testYearMonthPagingCrossesYearBoundaries() {
        XCTAssertEqual(YearMonth(year: 2026, month: 12).adding(months: 1), YearMonth(year: 2027, month: 1))
        XCTAssertEqual(YearMonth(year: 2026, month: 1).adding(months: -1), YearMonth(year: 2025, month: 12))
        XCTAssertEqual(YearMonth(year: 2026, month: 6).adding(months: -17), YearMonth(year: 2025, month: 1))
        XCTAssertEqual(YearMonth(year: 2026, month: 6).adding(months: 0), YearMonth(year: 2026, month: 6))
        XCTAssertTrue(YearMonth(year: 2026, month: 2) < YearMonth(year: 2026, month: 3))
        XCTAssertTrue(YearMonth(year: 2025, month: 12) < YearMonth(year: 2026, month: 1))
        XCTAssertFalse(YearMonth(year: 2026, month: 5) < YearMonth(year: 2026, month: 5))
        XCTAssertEqual(YearMonth(year: 2026, month: 12).title, "2026年12月")
        XCTAssertEqual(ChineseCalendar.daysInMonth(year: 2024, month: 2), 29)
        XCTAssertEqual(ChineseCalendar.daysInMonth(year: 2026, month: 2), 28)
    }
}
