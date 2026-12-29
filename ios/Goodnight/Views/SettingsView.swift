import SwiftUI
import UIKit

struct SettingsView: View {
    @EnvironmentObject private var store: GoodnightStore
    @EnvironmentObject private var notifications: NotificationManager
    @Environment(\.colorScheme) private var colorScheme

    @State private var editingKind: ReminderKind? = nil
    @State private var showClearConfirm = false
    @State private var copiedText: String? = nil

    var body: some View {
        let palette = Palette.of(colorScheme)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("设置")
                        .font(.largeTitle.bold())
                        .foregroundStyle(palette.textPrimary)
                    Text("把睡前节奏，调成你喜欢的样子")
                        .font(.footnote)
                        .foregroundStyle(palette.textSecondary)
                }

                remindersCard(palette: palette)
                notificationCard(palette: palette)
                appearanceCard(palette: palette)
                aboutCard(palette: palette)
                dataCard(palette: palette)

                Text("所有数据只保存在这台手机上，不需要账号，也不联网。凌晨 04:00 之前的打卡会记入前一天。")
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
                    .padding(.horizontal, 4)
            }
            .padding(.horizontal, 20)
            .padding(.top, 8)
            .padding(.bottom, 120)
        }
        .sheet(item: $editingKind) { kind in
            ReminderContentSheet(kind: kind)
                .environmentObject(store)
                .environmentObject(notifications)
        }
        .confirmationDialog("清除本地数据", isPresented: $showClearConfirm, titleVisibility: .visible) {
            Button("确认清除", role: .destructive) {
                store.clearAll()
            }
            Button("取消", role: .cancel) {}
        } message: {
            Text("这会删除全部打卡记录、历史统计、计划时间、提醒设置与自定义提示音频，且无法恢复。")
        }
        .alert("已复制", isPresented: Binding(get: { copiedText != nil }, set: { if !$0 { copiedText = nil } })) {
            Button("好", role: .cancel) { copiedText = nil }
        } message: {
            Text(copiedText ?? "")
        }
    }

    // MARK: - 睡前提醒

    private func remindersCard(palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("睡前提醒")
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            reminderSection(kind: .bed, palette: palette)
            Divider().opacity(0.4)
            reminderSection(kind: .phone, palette: palette)
            Text("提醒时间跟随首页「今日计划」中的时间，在首页轻点时间即可修改；完成当天对应打卡后，当天不再发送该提醒，第二天自动恢复。")
                .font(.caption)
                .foregroundStyle(palette.textSecondary)
        }
        .glassCard()
    }

    private func reminderSection(kind: ReminderKind, palette: Palette) -> some View {
        let content = store.content(for: kind)
        return VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(kind.title)
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(palette.textPrimary)
                    Text("每天 \(TimeText.hm(minutes: store.planMinutes(kind)))")
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)
                }
                Spacer()
                Toggle("", isOn: Binding(
                    get: { store.isEnabled(kind) },
                    set: { newValue in
                        store.setReminderEnabled(kind, newValue)
                        if newValue {
                            Task { await notifications.requestAuthorizationIfNeeded() }
                        }
                    }
                ))
                .labelsHidden()
                .tint(palette.accent)
            }
            Button {
                editingKind = kind
            } label: {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("自定义内容")
                            .font(.subheadline)
                            .foregroundStyle(palette.textPrimary)
                        Text(contentSummary(content))
                            .font(.caption)
                            .foregroundStyle(palette.textSecondary)
                            .lineLimit(1)
                    }
                    Spacer()
                    Image(systemName: "chevron.right")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(palette.textSecondary)
                }
                .padding(12)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(palette.card)
                )
            }
            .buttonStyle(.plain)
        }
    }

    private func contentSummary(_ content: ReminderContent) -> String {
        let custom = content.text.trimmingCharacters(in: .whitespacesAndNewlines)
        let textPart = custom.isEmpty ? "默认文案" : "文字「\(custom.prefix(10))\(custom.count > 10 ? "…" : "")」"
        if let audio = content.audioDisplayName {
            return "\(textPart) · 音频：\(audio)"
        }
        return "\(textPart) · 无音频"
    }

    // MARK: - 通知与灵动岛

    private func notificationCard(palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("通知与系统灵动岛")
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            notificationPermissionRow(palette: palette)
            Divider().opacity(0.4)
            islandRow(palette: palette)
            Text("iOS 通知由系统定时送达，无需后台权限。勿扰模式下可在系统设置中允许「今夜好眠」的时间敏感通知。应用在前台收到提醒时，会同时在灵动岛 / 实时活动显示；应用不在前台时，由系统通知（带提示音）送达，灵动岛不会自动弹出。")
                .font(.caption)
                .foregroundStyle(palette.textSecondary)
        }
        .glassCard()
    }

    private func notificationPermissionRow(palette: Palette) -> some View {
        let status = notifications.authorizationStatus
        let authorized = status == .authorized || status == .provisional || status == .ephemeral
        let subtitle: String
        if authorized {
            subtitle = "已开启，到点会弹出提醒通知并播放提示音"
        } else if status == .denied {
            subtitle = "已关闭，点击前往系统设置开启通知"
        } else {
            subtitle = "尚未开启，点击授权通知"
        }
        return Button {
            if status == .notDetermined {
                Task { await notifications.requestAuthorizationIfNeeded() }
            } else {
                notifications.openSystemSettings()
            }
        } label: {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("通知权限")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(palette.textPrimary)
                    Text(subtitle)
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)
                }
                Spacer()
                Text(authorized ? "已开启" : "去开启")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(authorized ? palette.success : palette.accent)
            }
        }
        .buttonStyle(.plain)
    }

    private func islandRow(palette: Palette) -> some View {
        let enabledBySystem = notifications.liveActivitiesEnabled
        let subtitle: String
        if !enabledBySystem {
            subtitle = "系统已关闭「实时活动」，可在系统设置中允许；关闭期间提醒由通知送达"
        } else if store.settings.systemIslandEnabled {
            subtitle = "已开启，应用在前台收到提醒时会显示在灵动岛 / 实时活动"
        } else {
            subtitle = "已关闭，提醒改用通知栏通知"
        }
        return HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text("系统灵动岛（实时活动）")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(palette.textPrimary)
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }
            Spacer()
            Toggle("", isOn: Binding(
                get: { store.settings.systemIslandEnabled },
                set: { newValue in
                    store.setSystemIslandEnabled(newValue)
                    if !enabledBySystem && newValue {
                        notifications.openSystemSettings()
                    }
                }
            ))
            .labelsHidden()
            .tint(palette.accent)
        }
    }

    // MARK: - 外观

    private func appearanceCard(palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("外观")
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            Picker("主题", selection: Binding(
                get: { store.settings.theme },
                set: { store.setTheme($0) }
            )) {
                ForEach(ThemeMode.allCases) { mode in
                    Text(mode.title).tag(mode)
                }
            }
            .pickerStyle(.segmented)
        }
        .glassCard()
    }

    // MARK: - 关于

    private func aboutCard(palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("关于")
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            HStack {
                Text("版本")
                    .font(.subheadline)
                    .foregroundStyle(palette.textPrimary)
                Spacer()
                Text("版本 \(appVersion)")
                    .font(.subheadline)
                    .foregroundStyle(palette.textSecondary)
            }
            Divider().opacity(0.4)
            copyRow(title: "GitHub", value: "aaaluan", palette: palette)
            Divider().opacity(0.4)
            copyRow(title: "微信", value: "z2172438863", palette: palette)
        }
        .glassCard()
    }

    private func copyRow(title: String, value: String, palette: Palette) -> some View {
        Button {
            UIPasteboard.general.string = value
            copiedText = "\(title)：\(value)"
        } label: {
            HStack {
                Text(title)
                    .font(.subheadline)
                    .foregroundStyle(palette.textPrimary)
                Spacer()
                Text(value)
                    .font(.subheadline)
                    .foregroundStyle(palette.textSecondary)
                Image(systemName: "doc.on.doc")
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }
        }
        .buttonStyle(.plain)
    }

    private var appVersion: String {
        Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0.0"
    }

    // MARK: - 数据

    private func dataCard(palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Button(role: .destructive) {
                showClearConfirm = true
            } label: {
                Text("清除本地数据")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(GlassButtonStyle())
            Text("删除全部打卡记录、设置与提醒（需二次确认）")
                .font(.caption)
                .foregroundStyle(palette.textSecondary)
        }
        .glassCard()
    }
}
