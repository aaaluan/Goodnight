import XCTest
@testable import Goodnight

final class PoemLibraryTests: XCTestCase {

    func testLibraryIsLargeEnoughForLongNonRepeatingCycle() {
        XCTAssertGreaterThanOrEqual(PoemLibrary.all.count, 100, "expected at least 100 poems, got \(PoemLibrary.all.count)")
    }

    func testIdsAreUniqueAndSequential() {
        XCTAssertEqual(PoemLibrary.all.indices.map { $0 + 1 }, PoemLibrary.ids)
        XCTAssertEqual(PoemLibrary.all.count, Set(PoemLibrary.ids).count)
        XCTAssertEqual(PoemLibrary.all.count, Set(PoemLibrary.all.map(\.title)).count)
    }

    func testEveryPoemIsWellFormed() {
        for poem in PoemLibrary.all {
            let label = "poem \(poem.id) \(poem.title)"
            XCTAssertFalse(poem.title.trimmingCharacters(in: .whitespaces).isEmpty, "\(label) has blank title")
            XCTAssertFalse(poem.dynasty.trimmingCharacters(in: .whitespaces).isEmpty, "\(label) has blank dynasty")
            XCTAssertFalse(poem.author.trimmingCharacters(in: .whitespaces).isEmpty, "\(label) has blank author")
            XCTAssertGreaterThanOrEqual(poem.lines.count, 4, "\(label) has too few lines")
            for line in poem.lines {
                XCTAssertFalse(line.trimmingCharacters(in: .whitespaces).isEmpty, "\(label) has blank line")
                XCTAssertGreaterThanOrEqual(line.count, 2, "\(label) line too short: \(line)")
                XCTAssertLessThanOrEqual(line.count, 9, "\(label) line too long for a column: \(line) (\(line.count))")
                XCTAssertFalse(line.contains { $0.isWhitespace }, "\(label) line contains whitespace: \(line)")
            }
            XCTAssertEqual(poem.lines.reduce(0) { $0 + $1.count }, poem.charCount, label)
            XCTAssertEqual("\(poem.dynasty)·\(poem.author)", poem.authorLine, label)
        }
    }

    func testLookupByIdFindsEveryPoemAndRejectsUnknownIds() {
        for poem in PoemLibrary.all {
            XCTAssertEqual(poem, PoemLibrary.byId(poem.id))
        }
        XCTAssertNil(PoemLibrary.byId(-1))
        XCTAssertNil(PoemLibrary.byId(PoemLibrary.all.count + 100))
        XCTAssertNotNil(PoemLibrary.byId(PoemLibrary.ids[0]))
    }

    func testFallbackIsStablePerDayAndCoversWholeLibraryWithinOneCycle() {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Asia/Shanghai")!
        let start = calendar.date(from: DateComponents(year: 2026, month: 12, day: 29, hour: 12))!
        let first = PoemLibrary.fallback(year: 2026, month: 12, day: 29)
        XCTAssertEqual(first, PoemLibrary.fallback(year: 2026, month: 12, day: 29))
        var seen = Set<Int>()
        for offset in 0..<PoemLibrary.all.count {
            let day = calendar.date(byAdding: .day, value: offset, to: start)!
            let c = calendar.dateComponents([.year, .month, .day], from: day)
            seen.insert(PoemLibrary.fallback(year: c.year!, month: c.month!, day: c.day!).id)
        }
        XCTAssertEqual(seen, Set(PoemLibrary.ids))
    }

    func testEveryFestivalAndSolarTermHasRelatedPoems() {
        let keys = ChineseCalendar.festivalKeys + ChineseCalendar.solarTermNames
        for key in keys {
            let related = PoemLibrary.poemsForOccasion(key)
            XCTAssertFalse(related.isEmpty, "no poems mapped to \(key)")
            XCTAssertEqual(related.count, Set(related).count, "duplicate poem ids for \(key)")
            for id in related {
                XCTAssertNotNil(PoemLibrary.byId(id), "\(key) maps to unknown poem id \(id)")
            }
        }
        XCTAssertTrue(PoemLibrary.poemsForOccasion("不存在的节日").isEmpty)
    }

    func testEveryAddedOccasionPoemIsTaggedToAnOccasion() {
        let tagged = Set(
            (ChineseCalendar.festivalKeys + ChineseCalendar.solarTermNames)
                .flatMap { PoemLibrary.poemsForOccasion($0) }
        )
        let untagged = PoemLibrary.all.filter { $0.id > 70 && !tagged.contains($0.id) }.map(\.title)
        XCTAssertTrue(untagged.isEmpty, "untagged occasion poems: \(untagged)")
    }

    func testPreferredPoemIdsFollowTheCalendarOccasions() {
        XCTAssertEqual(PoemLibrary.preferredPoemIds(year: 2026, month: 2, day: 17), [71, 73, 77])
        XCTAssertEqual(PoemLibrary.preferredPoemIds(year: 2026, month: 2, day: 16), [72])

        let combined = PoemLibrary.preferredPoemIds(year: 2026, month: 3, day: 20)
        let expected = Set(PoemLibrary.poemsForOccasion("龙抬头"))
            .union(PoemLibrary.poemsForOccasion("春分"))
        XCTAssertEqual(combined, expected)
        XCTAssertTrue(combined.contains(111))

        let snowy = PoemLibrary.preferredPoemIds(year: 2026, month: 12, day: 7)
        XCTAssertEqual(snowy, Set(PoemLibrary.poemsForOccasion("大雪")))
        XCTAssertTrue(snowy.isSuperset(of: [14, 19, 20, 106, 107]))

        XCTAssertTrue(PoemLibrary.preferredPoemIds(year: 2026, month: 12, day: 29).isEmpty)
    }
}
