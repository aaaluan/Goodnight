import Foundation

@MainActor
final class GoodnightStore: ObservableObject {
    static let shared = GoodnightStore()

    struct StateFile: Codable {
        var records: [String: SleepRecord] = [:]
        var settings: Settings = Settings()
    }

    @Published private(set) var records: [String: SleepRecord] = [:]
    @Published private(set) var settings: Settings = Settings()
    @Published var selectedTab: AppTab = .home

    private let stateURL: URL

    private init() {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Goodnight", isDirectory: true)
        try? FileManager.default.createDirectory(at: base, withIntermediateDirectories: true)
        stateURL = base.appendingPathComponent("state.json")
        load()
    }

    // MARK: - Derived

    var currentSleepDayKey: String { SleepDay.key(for: Date()) }

    var todayRecord: SleepRecord? { records[currentSleepDayKey] }

    var streak: Int {
        StreakCalculator.currentStreak(today: currentSleepDayKey, records: records)
    }

    func content(for kind: ReminderKind) -> ReminderContent {
        kind == .bed ? settings.bedContent : settings.phoneContent
    }

    func isEnabled(_ kind: ReminderKind) -> Bool {
        kind == .bed ? settings.bedEnabled : settings.phoneEnabled
    }

    func planMinutes(_ kind: ReminderKind) -> Int {
        kind == .bed ? settings.bedMinutes : settings.phoneMinutes
    }

    // MARK: - Check-in actions

    func toggleCheckIn(_ kind: ReminderKind, dayKey: String? = nil) {
        let key = dayKey ?? currentSleepDayKey
        switch kind {
        case .bed:
            if records[key]?.bedTime != nil {
                records[key]?.bedTime = nil
            } else {
                var record = records[key] ?? SleepRecord(sleepDay: key, bedTime: nil, phoneDownTime: nil)
                record.bedTime = Date()
                records[key] = record
            }
        case .phone:
            if records[key]?.phoneDownTime != nil {
                records[key]?.phoneDownTime = nil
            } else {
                var record = records[key] ?? SleepRecord(sleepDay: key, bedTime: nil, phoneDownTime: nil)
                record.phoneDownTime = Date()
                records[key] = record
            }
        }
        pruneEmpty(key)
        commit()
    }

    func setTime(_ kind: ReminderKind, minutes: Int, for dayKey: String) {
        guard let date = SleepDay.timestamp(forSleepDay: dayKey, minutes: minutes) else { return }
        setTime(kind, date: date, for: dayKey)
    }

    func setTime(_ kind: ReminderKind, date: Date, for dayKey: String) {
        var record = records[dayKey] ?? SleepRecord(sleepDay: dayKey, bedTime: nil, phoneDownTime: nil)
        switch kind {
        case .bed: record.bedTime = date
        case .phone: record.phoneDownTime = date
        }
        records[dayKey] = record
        commit()
    }

    func clearTime(_ kind: ReminderKind, for dayKey: String) {
        switch kind {
        case .bed: records[dayKey]?.bedTime = nil
        case .phone: records[dayKey]?.phoneDownTime = nil
        }
        pruneEmpty(dayKey)
        commit()
    }

    func deleteRecord(_ dayKey: String) {
        records.removeValue(forKey: dayKey)
        commit()
    }

    // MARK: - Settings

    func setPlanMinutes(_ kind: ReminderKind, minutes: Int) {
        if kind == .bed {
            settings.bedMinutes = minutes
        } else {
            settings.phoneMinutes = minutes
        }
        commit()
    }

    func setReminderEnabled(_ kind: ReminderKind, _ enabled: Bool) {
        if kind == .bed {
            settings.bedEnabled = enabled
        } else {
            settings.phoneEnabled = enabled
        }
        commit()
    }

    func setContent(_ kind: ReminderKind, _ content: ReminderContent) {
        if kind == .bed {
            settings.bedContent = content
        } else {
            settings.phoneContent = content
        }
        commit()
    }

    func setSystemIslandEnabled(_ enabled: Bool) {
        settings.systemIslandEnabled = enabled
        commit()
    }

    func setTheme(_ theme: ThemeMode) {
        settings.theme = theme
        persist()
    }

    func clearAll() {
        AudioPreviewPlayer.shared.stop()
        NotificationManager.shared.stopAllPreview()
        Task { await LiveActivityManager.shared.endAll() }
        ReminderMediaStore.deleteAll()
        records = [:]
        settings = Settings()
        settings.firstUseDay = SleepDay.key(for: Date())
        persist()
        NotificationManager.shared.reschedule()
    }

    // MARK: - Persistence

    private func pruneEmpty(_ dayKey: String) {
        if let record = records[dayKey], record.bedTime == nil && record.phoneDownTime == nil {
            records.removeValue(forKey: dayKey)
        }
    }

    private func commit() {
        persist()
        NotificationManager.shared.reschedule()
    }

    private func persist() {
        let state = StateFile(records: records, settings: settings)
        let encoder = JSONEncoder()
        encoder.dateEncodingStrategy = .iso8601
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        if let data = try? encoder.encode(state) {
            try? data.write(to: stateURL, options: .atomic)
        }
    }

    private func load() {
        let decoder = JSONDecoder()
        decoder.dateDecodingStrategy = .iso8601
        guard let data = try? Data(contentsOf: stateURL),
              let state = try? decoder.decode(StateFile.self, from: data) else {
            settings.firstUseDay = SleepDay.key(for: Date())
            persist()
            return
        }
        records = state.records
        settings = state.settings
    }
}
