import XCTest
@testable import Goodnight

final class PoemDeckTests: XCTestCase {
    private let ids = PoemLibrary.ids

    private var calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = TimeZone(identifier: "Asia/Shanghai")!
        c.locale = Locale(identifier: "zh_CN")
        return c
    }()

    private func day(_ offset: Int) -> String {
        SleepDay.shift("2026-12-29", by: offset, calendar: calendar)
    }

    private func draw(
        _ state: PoemDeckState?,
        _ today: String,
        _ ids: [Int],
        seed: UInt64,
        preferred: Set<Int> = []
    ) -> PoemDraw? {
        var rng = SeededGenerator(seed: seed)
        return PoemDeck.draw(state: state, today: today, allIds: ids, using: &rng, preferred: preferred)
    }

    func testFirstDrawStoresStateAndRemovesPickedPoemFromPile() {
        let first = draw(nil, day(0), ids, seed: 1)!
        XCTAssertTrue(ids.contains(first.poemId))
        XCTAssertEqual(first.state.date, day(0))
        XCTAssertEqual(first.state.currentId, first.poemId)
        XCTAssertEqual(first.state.remaining.count, ids.count - 1)
        XCTAssertFalse(first.state.remaining.contains(first.poemId))
        XCTAssertEqual(Set(first.state.remaining), Set(ids).subtracting([first.poemId]))
    }

    func testSameDayAlwaysReturnsTheSamePoemAndState() {
        let first = draw(nil, day(0), ids, seed: 1)!
        for _ in 0..<5 {
            let again = draw(first.state, day(0), ids, seed: 99)!
            XCTAssertEqual(first.poemId, again.poemId)
            XCTAssertEqual(first.state, again.state)
        }
    }

    func testFullCycleDealsEveryPoemExactlyOnce() {
        var state: PoemDeckState? = nil
        var seen: [Int] = []
        for i in 0..<ids.count {
            let next = draw(state, day(i), ids, seed: 7)!
            seen.append(next.poemId)
            state = next.state
        }
        XCTAssertEqual(seen.count, Set(seen).count)
        XCTAssertEqual(Set(seen), Set(ids))
        for i in 1..<seen.count {
            XCTAssertNotEqual(seen[i - 1], seen[i])
        }
    }

    func testNextCycleCoversEveryPoemAgainAndNeverStartsWithYesterdaysPoem() {
        var state: PoemDeckState? = nil
        var lastOfFirstCycle = -1
        for i in 0..<ids.count {
            let next = draw(state, day(i), ids, seed: 3)!
            state = next.state
            lastOfFirstCycle = next.poemId
        }
        var second: [Int] = []
        for i in 0..<ids.count {
            let next = draw(state, day(ids.count + i), ids, seed: 5)!
            state = next.state
            second.append(next.poemId)
        }
        XCTAssertNotEqual(lastOfFirstCycle, second.first)
        XCTAssertEqual(Set(second), Set(ids))
        for i in 1..<second.count {
            XCTAssertNotEqual(second[i - 1], second[i])
        }
    }

    func testManyCyclesNeverRepeatBackToBackAndKeepPileConsistent() {
        var rng = SeededGenerator(seed: 2026)
        var state: PoemDeckState? = nil
        var previous = -1
        for i in 0..<(ids.count * 4) {
            let next = PoemDeck.draw(state: state, today: day(i), allIds: ids, using: &rng)!
            XCTAssertNotEqual(previous, next.poemId)
            XCTAssertEqual(next.state.currentId, next.poemId)
            XCTAssertEqual(next.state.date, day(i))
            XCTAssertLessThan(next.state.remaining.count, ids.count)
            XCTAssertEqual(next.state.remaining.count, Set(next.state.remaining).count)
            XCTAssertTrue(next.state.remaining.allSatisfy { ids.contains($0) })
            XCTAssertFalse(next.state.remaining.contains(next.poemId))
            previous = next.poemId
            state = next.state
        }
    }

    func testRemovedPoemsAreDroppedFromPileAndStaleCurrentIsRedrawn() {
        let state = PoemDeckState(date: day(0), currentId: 999, remaining: [2, 999, 3, 2])
        let next = draw(state, day(1), [1, 2, 3, 4], seed: 1)!
        XCTAssertEqual(next.poemId, 2)
        XCTAssertEqual(next.state.remaining, [3])
        XCTAssertEqual(next.state.date, day(1))
    }

    func testStaleCurrentOnSameDayRedrawsFromSanitizedPile() {
        let state = PoemDeckState(date: day(0), currentId: 404, remaining: [3, 4])
        let next = draw(state, day(0), [1, 2, 3, 4], seed: 1)!
        XCTAssertEqual(next.poemId, 3)
        XCTAssertEqual(next.state.remaining, [4])
    }

    func testReshuffleNeverStartsWithYesterdaysPoemEvenWhenPileRunsOut() {
        let state = PoemDeckState(date: day(0), currentId: 2, remaining: [])
        for seed in 0..<30 {
            let next = draw(state, day(1), [1, 2, 3], seed: UInt64(seed))!
            XCTAssertNotEqual(next.poemId, 2)
            XCTAssertEqual(Set([next.poemId]).union(next.state.remaining), Set([1, 2, 3]))
            XCTAssertEqual(next.state.remaining.count, 2)
        }
    }

    func testCarriedOverPileDropsStalePreviousEntry() {
        let state = PoemDeckState(date: day(0), currentId: 2, remaining: [2, 3])
        let next = draw(state, day(1), [1, 2, 3], seed: 1)!
        XCTAssertEqual(next.poemId, 3)
        XCTAssertTrue(next.state.remaining.isEmpty)
    }

    func testSinglePoemLibraryStillDrawsThatPoem() {
        let state = PoemDeckState(date: day(0), currentId: 7, remaining: [])
        let next = draw(state, day(1), [7], seed: 1)!
        XCTAssertEqual(next.poemId, 7)
        XCTAssertEqual(next.state.currentId, 7)
        XCTAssertTrue(next.state.remaining.isEmpty)
        let sameDay = draw(next.state, day(1), [7], seed: 2)!
        XCTAssertEqual(sameDay.poemId, 7)
    }

    func testEmptyLibraryDrawsNothing() {
        XCTAssertNil(draw(nil, day(0), [], seed: 1))
    }

    func testPreferredPoemIsDealtWhenStillInThePile() {
        let preferredId = ids.last!
        let next = draw(nil, day(0), ids, seed: 1, preferred: [preferredId])!
        XCTAssertEqual(next.poemId, preferredId)
        XCTAssertFalse(next.state.remaining.contains(preferredId))
        XCTAssertEqual(Set(next.state.remaining), Set(ids).subtracting([preferredId]))
    }

    func testPreferredChoiceComesFromPileWithoutReorderingTheRest() {
        let state = PoemDeckState(date: day(0), currentId: 1, remaining: [2, 3, 4, 5, 6])
        let next = draw(state, day(1), [1, 2, 3, 4, 5, 6], seed: 1, preferred: [4, 6])!
        XCTAssertTrue(next.poemId == 4 || next.poemId == 6)
        XCTAssertEqual(next.state.remaining, [2, 3, 4, 5, 6].filter { $0 != next.poemId })
    }

    func testPreferredPoemAlreadyDealtFallsBackToNormalPick() {
        let state = PoemDeckState(date: day(0), currentId: 5, remaining: [6, 7, 8])
        let next = draw(state, day(1), [1, 2, 3, 4, 5, 6, 7, 8], seed: 1, preferred: [5])!
        XCTAssertEqual(next.poemId, 6)
        XCTAssertEqual(next.state.remaining, [7, 8])
    }

    func testPreferredPoemNeverRepeatsYesterdaysPoem() {
        let state = PoemDeckState(date: day(0), currentId: 5, remaining: [5, 6, 7])
        let next = draw(state, day(1), [1, 2, 3, 4, 5, 6, 7], seed: 1, preferred: [5])!
        XCTAssertEqual(next.poemId, 6)
        XCTAssertNotEqual(next.poemId, 5)
    }

    func testSameDayDrawStaysFixedEvenIfPreferenceChanges() {
        let first = draw(nil, day(0), ids, seed: 1, preferred: [ids[2]])!
        XCTAssertEqual(first.poemId, ids[2])
        let again = draw(first.state, day(0), ids, seed: 99, preferred: [ids[3]])!
        XCTAssertEqual(first.poemId, again.poemId)
        XCTAssertEqual(first.state, again.state)
    }

    func testFullCycleWithFrequentPreferencesStillDealsEveryPoemOnce() {
        var state: PoemDeckState? = nil
        var seen: [Int] = []
        for i in 0..<ids.count {
            let preferred: Set<Int> = [ids[(i * 7) % ids.count], ids[(i * 7 + 1) % ids.count]]
            let available = state?.remaining.filter { preferred.contains($0) } ?? []
            let next = draw(state, day(i), ids, seed: UInt64(i + 1), preferred: preferred)!
            if state == nil || !available.isEmpty {
                XCTAssertTrue(preferred.contains(next.poemId), "day \(i): expected one of \(preferred) but got \(next.poemId)")
            }
            seen.append(next.poemId)
            state = next.state
        }
        XCTAssertEqual(seen.count, ids.count)
        XCTAssertEqual(Set(seen), Set(ids))
        for i in 1..<seen.count {
            XCTAssertNotEqual(seen[i - 1], seen[i])
        }
    }
}
