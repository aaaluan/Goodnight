import Foundation

enum ReminderMediaError: Error {
    case unsupportedFormat
    case failed
}

/// 导入的提示音频直接放进 Library/Sounds，UNNotificationSound(named:) 会按文件名从这里取。
enum ReminderMediaStore {
    static let supportedExtensions: Set<String> = [
        "mp3", "wav", "m4a", "aac", "ogg", "oga", "opus", "flac", "amr", "awb", "mid", "midi", "mka", "caf", "aif", "aiff"
    ]

    static var soundsDirectory: URL {
        let base = FileManager.default.urls(for: .libraryDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("Sounds", isDirectory: true)
        if !FileManager.default.fileExists(atPath: base.path) {
            try? FileManager.default.createDirectory(at: base, withIntermediateDirectories: true)
        }
        return base
    }

    static func url(for fileName: String) -> URL {
        soundsDirectory.appendingPathComponent(fileName)
    }

    static func importAudio(from source: URL, kind: ReminderKind) throws -> (fileName: String, displayName: String) {
        let ext = source.pathExtension.lowercased()
        guard supportedExtensions.contains(ext) else { throw ReminderMediaError.unsupportedFormat }
        let didAccess = source.startAccessingSecurityScopedResource()
        defer { if didAccess { source.stopAccessingSecurityScopedResource() } }
        let fileName = "\(kind.audioPrefix)_\(Int(Date().timeIntervalSince1970)).\(ext)"
        let target = url(for: fileName)
        do {
            try? FileManager.default.removeItem(at: target)
            try FileManager.default.copyItem(at: source, to: target)
            return (fileName, source.lastPathComponent)
        } catch {
            throw ReminderMediaError.failed
        }
    }

    static func delete(fileName: String?) {
        guard let fileName else { return }
        try? FileManager.default.removeItem(at: url(for: fileName))
    }

    static func deleteAll() {
        try? FileManager.default.removeItem(at: soundsDirectory)
    }
}
