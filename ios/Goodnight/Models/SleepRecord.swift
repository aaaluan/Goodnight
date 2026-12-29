import Foundation

struct SleepRecord: Codable, Equatable, Identifiable {
    let sleepDay: String
    var bedTime: Date?
    var phoneDownTime: Date?

    var id: String { sleepDay }
    var isSuccess: Bool { bedTime != nil }
    var isComplete: Bool { bedTime != nil && phoneDownTime != nil }
}
