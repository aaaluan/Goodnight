import Foundation

struct PoemDeckState: Codable, Equatable {
    var date: String?
    var currentId: Int?
    var remaining: [Int]
}

struct PoemDraw: Equatable {
    let state: PoemDeckState
    let poemId: Int
}

/// Deterministic generator (SplitMix64) so splash decorations and tests are reproducible.
struct SeededGenerator: RandomNumberGenerator {
    private var state: UInt64

    init(seed: UInt64) {
        state = seed
    }

    mutating func next() -> UInt64 {
        state &+= 0x9E3779B97F4A7C15
        var z = state
        z = (z ^ (z >> 30)) &* 0xBF58476D1CE4E5B9
        z = (z ^ (z >> 27)) &* 0x94D049BB133111EB
        return z ^ (z >> 31)
    }
}

/// Shuffle-bag scheduler: the whole library is shuffled into a draw pile and dealt one poem per
/// day; the pile is reshuffled only after every poem has appeared once, and never starts with
/// the previous day's poem. When preferred ids are still in the pile, one of them is dealt
/// first (festival / solar-term days), without breaking the no-repeat and full-cycle rules.
enum PoemDeck {
    static func draw(
        state: PoemDeckState?,
        today: String,
        allIds: [Int],
        preferred: Set<Int> = []
    ) -> PoemDraw? {
        var rng = SystemRandomNumberGenerator()
        return draw(state: state, today: today, allIds: allIds, using: &rng, preferred: preferred)
    }

    static func draw<R: RandomNumberGenerator>(
        state: PoemDeckState?,
        today: String,
        allIds: [Int],
        using random: inout R,
        preferred: Set<Int> = []
    ) -> PoemDraw? {
        if allIds.isEmpty { return nil }
        let valid = Set(allIds)
        let current: Int? = state?.currentId.flatMap { valid.contains($0) ? $0 : nil }
        if let state, state.date == today, let current {
            return PoemDraw(state: state, poemId: current)
        }
        let previous = current
        var remaining = distinctPreservingOrder(
            (state?.remaining ?? []).filter { valid.contains($0) && $0 != previous }
        )
        if remaining.isEmpty {
            remaining = reshuffle(allIds: allIds, previous: previous, using: &random)
        }
        let candidates = remaining.filter { preferred.contains($0) && $0 != previous }
        let picked: Int
        if candidates.isEmpty {
            picked = remaining[0]
        } else {
            picked = candidates[Int.random(in: 0..<candidates.count, using: &random)]
        }
        return PoemDraw(
            state: PoemDeckState(
                date: today,
                currentId: picked,
                remaining: remaining.filter { $0 != picked }
            ),
            poemId: picked
        )
    }

    private static func distinctPreservingOrder(_ values: [Int]) -> [Int] {
        var seen = Set<Int>()
        return values.filter { seen.insert($0).inserted }
    }

    private static func reshuffle<R: RandomNumberGenerator>(
        allIds: [Int],
        previous: Int?,
        using random: inout R
    ) -> [Int] {
        var pile = distinctPreservingOrder(allIds)
        pile.shuffle(using: &random)
        if pile.count > 1 && pile.first == previous {
            let swapWith = 1 + Int.random(in: 0..<(pile.count - 1), using: &random)
            pile.swapAt(0, swapWith)
        }
        return pile
    }
}
