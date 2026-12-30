import Foundation

@MainActor
final class PoemStore: ObservableObject {
    static let shared = PoemStore()

    @Published private(set) var poem: Poem?

    private var state: PoemDeckState?
    private let fileURL: URL

    private init() {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Goodnight", isDirectory: true)
        try? FileManager.default.createDirectory(at: base, withIntermediateDirectories: true)
        fileURL = base.appendingPathComponent("poem.json")
        if let data = try? Data(contentsOf: fileURL),
           let saved = try? JSONDecoder().decode(PoemDeckState.self, from: data) {
            state = saved
        }
        refresh()
    }

    /// Draws the poem of the calendar day: it stays fixed until midnight, and festival or
    /// solar-term days prefer related poems while keeping the full-cycle shuffle bag.
    func refresh(now: Date = Date(), calendar: Calendar = .current) {
        let today = SleepDay.dayString(now, calendar: calendar)
        let comps = calendar.dateComponents([.year, .month, .day], from: now)
        guard let year = comps.year, let month = comps.month, let day = comps.day else { return }
        let preferred = PoemLibrary.preferredPoemIds(year: year, month: month, day: day)
        guard let draw = PoemDeck.draw(
            state: state,
            today: today,
            allIds: PoemLibrary.ids,
            preferred: preferred
        ) else { return }
        if draw.state != state {
            state = draw.state
            persist()
        }
        poem = PoemLibrary.byId(draw.poemId) ?? PoemLibrary.fallback(year: year, month: month, day: day)
    }

    private func persist() {
        guard let state else { return }
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        if let data = try? encoder.encode(state) {
            try? data.write(to: fileURL, options: .atomic)
        }
    }
}
