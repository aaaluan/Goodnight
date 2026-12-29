import AVFoundation
import Foundation

/// 应用内预览时循环播放自定义音频，最长 180 秒；真实提醒的声音由系统通知播放（iOS 上限约 30 秒）。
@MainActor
final class AudioPreviewPlayer {
    static let shared = AudioPreviewPlayer()

    private var player: AVAudioPlayer?
    private var stopTask: Task<Void, Never>?

    func play(fileName: String) {
        stop()
        let url = ReminderMediaStore.url(for: fileName)
        guard FileManager.default.fileExists(atPath: url.path) else { return }
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.playback, mode: .default, options: [.duckOthers])
        try? session.setActive(true)
        guard let audioPlayer = try? AVAudioPlayer(contentsOf: url) else { return }
        audioPlayer.numberOfLoops = -1
        audioPlayer.prepareToPlay()
        audioPlayer.play()
        player = audioPlayer
        stopTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 180_000_000_000)
            guard !Task.isCancelled else { return }
            self?.stop()
        }
    }

    func stop() {
        stopTask?.cancel()
        stopTask = nil
        player?.stop()
        player = nil
        try? AVAudioSession.sharedInstance().setActive(false, options: [.notifyOthersOnDeactivation])
    }
}
