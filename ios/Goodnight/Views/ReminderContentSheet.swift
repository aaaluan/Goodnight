import SwiftUI
import UniformTypeIdentifiers

struct ReminderContentSheet: View {
    let kind: ReminderKind

    @EnvironmentObject private var store: GoodnightStore
    @EnvironmentObject private var notifications: NotificationManager
    @Environment(\.dismiss) private var dismiss
    @Environment(\.colorScheme) private var colorScheme

    @State private var text: String = ""
    @State private var audioFileName: String? = nil
    @State private var audioDisplayName: String? = nil
    @State private var originalAudioFileName: String? = nil
    @State private var newlyImportedFileName: String? = nil
    @State private var showFileImporter = false
    @State private var importError: String? = nil
    @State private var previewing = false

    var body: some View {
        let palette = Palette.of(colorScheme)
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    Text("提示文字（最多 60 字，留空使用默认文案）")
                        .font(.footnote)
                        .foregroundStyle(palette.textSecondary)
                    TextField(kind.defaultText, text: $text, axis: .vertical)
                        .lineLimit(2...4)
                        .textFieldStyle(.plain)
                        .padding(14)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(palette.card)
                        )
                        .foregroundStyle(palette.textPrimary)
                        .onChange(of: text) { _, newValue in
                            if newValue.count > 60 {
                                text = String(newValue.prefix(60))
                            }
                        }

                    Text("提示音频")
                        .font(.footnote)
                        .foregroundStyle(palette.textSecondary)
                    HStack(alignment: .top) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(audioDisplayName ?? "未选择")
                                .font(.subheadline)
                                .foregroundStyle(palette.textPrimary)
                            Text("支持 mp3、wav、m4a、aac、flac、ogg 等。系统通知提示音建议不超过 30 秒（wav / caf / aiff 最稳），应用内预览可循环播放约 3 分钟。")
                                .font(.caption2)
                                .foregroundStyle(palette.textSecondary)
                        }
                        Spacer()
                        Button(audioFileName == nil ? "选择" : "更换") {
                            showFileImporter = true
                        }
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(palette.accent)
                    }
                    .padding(14)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(palette.card)
                    )

                    if audioFileName != nil {
                        Button("移除音频") {
                            removeAudio()
                        }
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.red)
                    }

                    if let importError {
                        Text(importError)
                            .font(.footnote)
                            .foregroundStyle(.red)
                    }

                    Text("到点后以系统通知和提示音提醒；应用在前台时会同时在灵动岛 / 实时活动显示。连接耳机时系统会把通知提示音送到耳机。")
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)

                    VStack(spacing: 10) {
                        Button("预览提醒") {
                            preview()
                        }
                        .buttonStyle(GlassButtonStyle())

                        HStack(spacing: 10) {
                            Button("取消") {
                                cancel()
                            }
                            .buttonStyle(GlassButtonStyle())

                            Button("保存") {
                                save()
                            }
                            .buttonStyle(GlassButtonStyle(emphasized: true))
                        }
                    }
                    .padding(.top, 4)
                }
                .padding(20)
            }
            .background(
                LinearGradient(
                    colors: [palette.backgroundTop, palette.backgroundBottom],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .ignoresSafeArea()
            )
            .navigationTitle("提醒内容 · \(kind.title)")
            .navigationBarTitleDisplayMode(.inline)
        }
        .onAppear(perform: loadContent)
        .onDisappear { stopPreviewIfNeeded() }
        .fileImporter(
            isPresented: $showFileImporter,
            allowedContentTypes: [.audio],
            allowsMultipleSelection: false
        ) { result in
            handleImport(result)
        }
    }

    private func loadContent() {
        let content = store.content(for: kind)
        text = content.text
        audioFileName = content.audioFileName
        audioDisplayName = content.audioDisplayName
        originalAudioFileName = content.audioFileName
    }

    private func handleImport(_ result: Result<[URL], Error>) {
        importError = nil
        switch result {
        case .success(let urls):
            guard let url = urls.first else { return }
            do {
                let imported = try ReminderMediaStore.importAudio(from: url, kind: kind)
                if let previousNew = newlyImportedFileName, previousNew != originalAudioFileName {
                    ReminderMediaStore.delete(fileName: previousNew)
                }
                newlyImportedFileName = imported.fileName
                audioFileName = imported.fileName
                audioDisplayName = imported.displayName
            } catch ReminderMediaError.unsupportedFormat {
                importError = "不支持的文件格式，请选择音频文件（mp3、wav、m4a、aac、flac、ogg 等）"
            } catch {
                importError = "导入失败，请换一个文件重试"
            }
        case .failure:
            importError = "导入失败，请换一个文件重试"
        }
    }

    private func removeAudio() {
        if let fileName = audioFileName, fileName != originalAudioFileName {
            ReminderMediaStore.delete(fileName: fileName)
            newlyImportedFileName = nil
        }
        audioFileName = nil
        audioDisplayName = nil
    }

    private func preview() {
        previewing = true
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        let message = trimmed.isEmpty ? kind.defaultText : trimmed
        notifications.postPreview(kind: kind, text: text, audioFileName: audioFileName)
        if store.settings.systemIslandEnabled {
            LiveActivityManager.shared.start(
                kind: kind,
                title: "\(kind.title)（预览）",
                message: message,
                timeText: "预览",
                isPreview: true
            )
        }
        if let fileName = audioFileName {
            AudioPreviewPlayer.shared.play(fileName: fileName)
        }
    }

    private func stopPreviewIfNeeded() {
        guard previewing else { return }
        previewing = false
        notifications.stopPreview(kind: kind)
        AudioPreviewPlayer.shared.stop()
        Task { await LiveActivityManager.shared.endPreview() }
    }

    private func save() {
        stopPreviewIfNeeded()
        if let original = originalAudioFileName, original != audioFileName {
            ReminderMediaStore.delete(fileName: original)
        }
        let content = ReminderContent(
            text: text.trimmingCharacters(in: .whitespacesAndNewlines),
            audioFileName: audioFileName,
            audioDisplayName: audioDisplayName
        )
        store.setContent(kind, content)
        newlyImportedFileName = nil
        dismiss()
    }

    private func cancel() {
        if let newFile = newlyImportedFileName, newFile != originalAudioFileName {
            ReminderMediaStore.delete(fileName: newFile)
        }
        newlyImportedFileName = nil
        stopPreviewIfNeeded()
        dismiss()
    }
}
