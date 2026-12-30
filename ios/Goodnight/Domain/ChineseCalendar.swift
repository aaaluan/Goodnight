import Foundation

enum OccasionKind: Int {
    case festival = 0
    case solarTerm = 1
}

/// A traditional Chinese festival or one of the 24 solar terms.
struct Occasion: Hashable {
    let key: String
    let name: String
    let shortName: String
    let kind: OccasionKind
}

struct LunarDate: Equatable {
    let year: Int
    let month: Int
    let day: Int
    let isLeapMonth: Bool
}

struct MonthOccasion: Equatable {
    let day: Int
    let occasion: Occasion
}

/// Gregorian year + month, used by the history month picker and month paging.
struct YearMonth: Hashable, Comparable {
    let year: Int
    let month: Int

    init(year: Int, month: Int) {
        self.year = year
        self.month = month
    }

    init(date: Date, calendar: Calendar = .current) {
        let c = calendar.dateComponents([.year, .month], from: date)
        self.year = c.year ?? 2000
        self.month = c.month ?? 1
    }

    var title: String { "\(year)年\(month)月" }

    func adding(months delta: Int) -> YearMonth {
        let total = year * 12 + (month - 1) + delta
        return YearMonth(year: total / 12, month: total % 12 + 1)
    }

    static func < (lhs: YearMonth, rhs: YearMonth) -> Bool {
        lhs.year == rhs.year ? lhs.month < rhs.month : lhs.year < rhs.year
    }
}

/// Chinese calendar helper: lunar conversion (1900-2100), traditional festivals and the 24 solar
/// terms (2000-2099, "寿星公式" with the published 21st-century constants and exception years).
enum ChineseCalendar {
    static let solarTermFirstYear = 2000
    static let solarTermLastYear = 2099

    private static let lunarFirstYear = 1900
    private static let lunarLastYear = 2100

    // Lunar year info for 1900..2100: low 4 bits = leap month (0 = none), bit 0x10000 = leap month
    // has 30 days, bits 0x8000..0x10 = months 1..12 (1 = 30 days, 0 = 29 days).
    private static let lunarInfo: [Int] = [
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2, // 1900-1909
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977, // 1910-1919
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970, // 1920-1929
        0x06566, 0x0d4a0, 0x0ea50, 0x16a95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950, // 1930-1939
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557, // 1940-1949
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0, // 1950-1959
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0, // 1960-1969
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6, // 1970-1979
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570, // 1980-1989
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x05ac0, 0x0ab60, 0x096d5, 0x092e0, // 1990-1999
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5, // 2000-2009
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930, // 2010-2019
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, // 2020-2029
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45, // 2030-2039
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0, // 2040-2049
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06aa0, 0x1a6c4, 0x0aae0, // 2050-2059
        0x092e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4, // 2060-2069
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0, // 2070-2079
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160, // 2080-2089
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252, // 2090-2099
        0x0d520, // 2100
    ]

    private static let springFestival = Occasion(key: "春节", name: "春节", shortName: "春节", kind: .festival)
    private static let lanternFestival = Occasion(key: "元宵", name: "元宵节", shortName: "元宵", kind: .festival)
    private static let dragonHeadRaising = Occasion(key: "龙抬头", name: "龙抬头", shortName: "龙抬头", kind: .festival)
    private static let dragonBoatFestival = Occasion(key: "端午", name: "端午节", shortName: "端午", kind: .festival)
    private static let qixiFestival = Occasion(key: "七夕", name: "七夕节", shortName: "七夕", kind: .festival)
    private static let midAutumnFestival = Occasion(key: "中秋", name: "中秋节", shortName: "中秋", kind: .festival)
    private static let doubleNinthFestival = Occasion(key: "重阳", name: "重阳节", shortName: "重阳", kind: .festival)
    private static let labaFestival = Occasion(key: "腊八", name: "腊八节", shortName: "腊八", kind: .festival)
    private static let newYearsEve = Occasion(key: "除夕", name: "除夕", shortName: "除夕", kind: .festival)

    static let solarTermNames: [String] = [
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分",
        "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
        "小暑", "大暑", "立秋", "处暑", "白露", "秋分",
        "寒露", "霜降", "立冬", "小雪", "大雪", "冬至",
    ]

    private static let solarTermOccasions: [Occasion] = solarTermNames.map {
        Occasion(key: $0, name: $0, shortName: $0, kind: .solarTerm)
    }

    static let festivalKeys: [String] = ["春节", "元宵", "龙抬头", "端午", "七夕", "中秋", "重阳", "腊八", "除夕"]

    // 21st-century C constants of the "寿星公式", in solarTermNames order.
    private static let solarTermC: [Double] = [
        5.39, 20.12, 3.87, 18.73, 5.63, 20.645, 4.81, 20.10,
        5.52, 21.04, 5.675, 21.37, 7.105, 22.83, 7.50, 23.13,
        7.645, 23.04, 8.32, 23.45, 7.45, 22.36, 7.18, 21.93,
    ]

    // Published exception years of the 21st-century formula: year -> (term index -> day offset).
    private static let solarTermDelta: [Int: [Int: Int]] = [
        2002: [14: 1],   // 立秋 8月8日
        2008: [9: 1],    // 小满 5月21日
        2016: [12: 1],   // 小暑 7月7日
        2021: [23: -1],  // 冬至 12月21日
        2026: [3: -1],   // 雨水 2月18日
        2082: [1: 1],    // 大寒 1月20日
    ]

    private static func leapMonth(_ year: Int) -> Int {
        lunarInfo[year - lunarFirstYear] & 0xf
    }

    private static func leapDays(_ year: Int) -> Int {
        guard leapMonth(year) != 0 else { return 0 }
        return (lunarInfo[year - lunarFirstYear] & 0x10000) != 0 ? 30 : 29
    }

    private static func monthDays(year: Int, month: Int) -> Int {
        (lunarInfo[year - lunarFirstYear] & (0x10000 >> month)) != 0 ? 30 : 29
    }

    private static func yearDays(_ year: Int) -> Int {
        var sum = 348
        var bit = 0x8000
        while bit > 0x8 {
            if (lunarInfo[year - lunarFirstYear] & bit) != 0 { sum += 1 }
            bit >>= 1
        }
        return sum + leapDays(year)
    }

    /// Days since 1970-01-01 of a proleptic Gregorian date (Hinnant's civil-from-days).
    static func dayNumber(year: Int, month: Int, day: Int) -> Int {
        let y = month <= 2 ? year - 1 : year
        let era = (y >= 0 ? y : y - 399) / 400
        let yoe = y - era * 400
        let doy = (153 * (month + (month > 2 ? -3 : 9)) + 2) / 5 + day - 1
        let doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    private static func floorDiv(_ a: Int, _ b: Int) -> Int {
        let q = a / b
        let r = a % b
        return (r != 0 && ((r < 0) != (b < 0))) ? q - 1 : q
    }

    static func daysInMonth(year: Int, month: Int) -> Int {
        switch month {
        case 1, 3, 5, 7, 8, 10, 12: return 31
        case 4, 6, 9, 11: return 30
        default:
            let leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
            return leap ? 29 : 28
        }
    }

    static func lunarOf(year: Int, month: Int, day: Int) -> LunarDate? {
        let base = dayNumber(year: 1900, month: 1, day: 31)
        let number = dayNumber(year: year, month: month, day: day)
        guard number >= base, number <= dayNumber(year: 2100, month: 12, day: 31) else { return nil }
        var offset = number - base
        var lunarYear = lunarFirstYear
        while lunarYear <= lunarLastYear {
            let days = yearDays(lunarYear)
            if offset < days { break }
            offset -= days
            lunarYear += 1
        }
        if lunarYear > lunarLastYear { return nil }
        let leap = leapMonth(lunarYear)
        var lunarMonth = 1
        var isLeap = false
        while true {
            let days = isLeap ? leapDays(lunarYear) : monthDays(year: lunarYear, month: lunarMonth)
            if offset < days { break }
            offset -= days
            if leap > 0 && !isLeap && lunarMonth == leap {
                isLeap = true
            } else {
                isLeap = false
                lunarMonth += 1
            }
        }
        return LunarDate(year: lunarYear, month: lunarMonth, day: offset + 1, isLeapMonth: isLeap)
    }

    static func lunarOf(_ date: Date, calendar: Calendar = .current) -> LunarDate? {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        guard let year = c.year, let month = c.month, let day = c.day else { return nil }
        return lunarOf(year: year, month: month, day: day)
    }

    static func festivalOf(year: Int, month: Int, day: Int) -> Occasion? {
        guard let lunar = lunarOf(year: year, month: month, day: day), !lunar.isLeapMonth else { return nil }
        switch (lunar.month, lunar.day) {
        case (1, 1): return springFestival
        case (1, 15): return lanternFestival
        case (2, 2): return dragonHeadRaising
        case (5, 5): return dragonBoatFestival
        case (7, 7): return qixiFestival
        case (8, 15): return midAutumnFestival
        case (9, 9): return doubleNinthFestival
        case (12, 8): return labaFestival
        default:
            if lunar.month == 12 && lunar.day == monthDays(year: lunar.year, month: 12) {
                return newYearsEve
            }
            return nil
        }
    }

    static func festivalOf(_ date: Date, calendar: Calendar = .current) -> Occasion? {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        guard let year = c.year, let month = c.month, let day = c.day else { return nil }
        return festivalOf(year: year, month: month, day: day)
    }

    /// Date of the index-th solar term of year (0 = 小寒 … 23 = 冬至); nil outside 2000-2099.
    static func solarTermDate(year: Int, index: Int) -> (month: Int, day: Int)? {
        guard year >= solarTermFirstYear, year <= solarTermLastYear, (0..<24).contains(index) else { return nil }
        let y = year - solarTermFirstYear
        // January/February terms count the leap day of 2000 (a leap year) differently.
        let leapYears = index <= 3 ? floorDiv(y - 1, 4) : y / 4
        let base = Int(floor(Double(y) * 0.24219 + solarTermC[index]))
        let day = base - leapYears + (solarTermDelta[year]?[index] ?? 0)
        return (index / 2 + 1, day)
    }

    /// The solar term falling on the given date, or nil when it is not a term day.
    static func solarTermOf(year: Int, month: Int, day: Int) -> Occasion? {
        guard year >= solarTermFirstYear, year <= solarTermLastYear, (1...12).contains(month) else { return nil }
        let first = (month - 1) * 2
        for index in [first, first + 1] {
            if let term = solarTermDate(year: year, index: index), term.month == month, term.day == day {
                return solarTermOccasions[index]
            }
        }
        return nil
    }

    static func solarTermOf(_ date: Date, calendar: Calendar = .current) -> Occasion? {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        guard let year = c.year, let month = c.month, let day = c.day else { return nil }
        return solarTermOf(year: year, month: month, day: day)
    }

    /// Traditional festival first, then solar term; empty on ordinary days.
    static func occasionsOf(year: Int, month: Int, day: Int) -> [Occasion] {
        var result: [Occasion] = []
        if let festival = festivalOf(year: year, month: month, day: day) { result.append(festival) }
        if let term = solarTermOf(year: year, month: month, day: day) { result.append(term) }
        return result
    }

    static func occasionsOf(_ date: Date, calendar: Calendar = .current) -> [Occasion] {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        guard let year = c.year, let month = c.month, let day = c.day else { return [] }
        return occasionsOf(year: year, month: month, day: day)
    }

    static func occasionsOf(dayKey: String) -> [Occasion] {
        let parts = dayKey.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return [] }
        return occasionsOf(year: parts[0], month: parts[1], day: parts[2])
    }

    /// All festivals and solar terms of month, sorted by date (festival before term on one day).
    static func occasionsInMonth(year: Int, month: Int) -> [MonthOccasion] {
        guard (1...12).contains(month) else { return [] }
        var result: [MonthOccasion] = []
        for day in 1...daysInMonth(year: year, month: month) {
            if let festival = festivalOf(year: year, month: month, day: day) {
                result.append(MonthOccasion(day: day, occasion: festival))
            }
        }
        if year >= solarTermFirstYear && year <= solarTermLastYear {
            let first = (month - 1) * 2
            for index in [first, first + 1] {
                guard let term = solarTermDate(year: year, index: index), term.month == month else { continue }
                result.append(MonthOccasion(day: term.day, occasion: solarTermOccasions[index]))
            }
        }
        return result.sorted { a, b in
            if a.day != b.day { return a.day < b.day }
            return a.occasion.kind.rawValue < b.occasion.kind.rawValue
        }
    }
}
