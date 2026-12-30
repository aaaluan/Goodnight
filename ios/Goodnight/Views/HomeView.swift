import SwiftUI

struct HomeView: View {
    @EnvironmentObject private var store: GoodnightStore
    @EnvironmentObject private var poems: PoemStore
    @Environment(\.colorScheme) private var colorScheme

    @State private var now = Date()
    @State private var showBedPlan = false
    @State private var showPhonePlan = false
    @State private var editBed = false
    @State private var editPhone = false

    private let timer = Timer.publish(every: 30, on: .main, in: .common).autoconnect()

    var body: some View {
        let palette = Palette.of(colorScheme)
        let todayKey = SleepDay.key(for: now)
        let record = store.records[todayKey]
        let streak = StreakCalculator.currentStreak(today: todayKey, records: store.records)

        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                header(palette: palette)
                streakCard(streak: streak, record: record, palette: palette)
                planCard(palette: palette)
                checkInSection(record: record, palette: palette)
                if record?.bedTime != nil {
                    goodnightCard(record: record, palette: palette)
                }
                if let poem = poems.poem {
                    DailyPoemCard(poem: poem)
                        .padding(.top, 4)
                }
                Text("完成上床打卡即算当天打卡成功；凌晨 04:00 前的打卡计入前一天")
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
                    .padding(.top, 2)
            }
            .padding(.horizontal, 20)
            .padding(.top, 8)
            .padding(.bottom, 120)
        }
        .onReceive(timer) { now = $0 }
        .sheet(isPresented: $showBedPlan) {
            TimeEditSheet(title: "计划上床时间", initialMinutes: store.settings.bedMinutes) { minutes in
                store.setPlanMinutes(.bed, minutes: minutes)
            }
        }
        .sheet(isPresented: $showPhonePlan) {
            TimeEditSheet(title: "计划放下手机时间", initialMinutes: store.settings.phoneMinutes) { minutes in
                store.setPlanMinutes(.phone, minutes: minutes)
            }
        }
        .sheet(isPresented: $editBed) {
            TimeEditSheet(
                title: "修改上床时间",
                initialMinutes: TimeText.minutesOfDay(record?.bedTime ?? now)
            ) { minutes in
                store.setTime(.bed, minutes: minutes, for: todayKey)
            }
        }
        .sheet(isPresented: $editPhone) {
            TimeEditSheet(
                title: "修改放下手机时间",
                initialMinutes: TimeText.minutesOfDay(record?.phoneDownTime ?? now)
            ) { minutes in
                store.setTime(.phone, minutes: minutes, for: todayKey)
            }
        }
    }

    private func header(palette: Palette) -> some View {
        HStack(alignment: .top) {
            VStack(alignment: .leading, spacing: 4) {
                Text(TimeText.dateHeader(now))
                    .font(.subheadline)
                    .foregroundStyle(palette.textSecondary)
                Text(TimeText.greeting(for: now))
                    .font(.largeTitle.bold())
                    .foregroundStyle(palette.textPrimary)
            }
            Spacer()
            Button {
                store.setTheme(colorScheme == .dark ? .light : .dark)
            } label: {
                Image(systemName: colorScheme == .dark ? "sun.max.fill" : "moon.stars.fill")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(palette.accent)
                    .frame(width: 42, height: 42)
                    .background(.ultraThinMaterial, in: Circle())
                    .overlay(Circle().stroke(palette.stroke, lineWidth: 1))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(colorScheme == .dark ? "切换为浅色模式" : "切换为深色模式")
        }
    }

    private func streakCard(streak: Int, record: SleepRecord?, palette: Palette) -> some View {
        let hasBed = record?.bedTime != nil
        let hasPhone = record?.phoneDownTime != nil
        let subtitle: String
        if hasBed && hasPhone {
            subtitle = "今晚的打卡都已完成，继续保持"
        } else if hasBed {
            subtitle = "今天已打卡成功，放下手机时也可以顺手记一下"
        } else if streak > 0 {
            subtitle = "今天完成上床打卡，连续天数就能延续"
        } else {
            subtitle = "完成今天的上床打卡，开启你的连续记录"
        }
        return VStack(alignment: .leading, spacing: 6) {
            Text("连续坚持 \(streak) 天")
                .font(.title2.bold())
                .foregroundStyle(palette.textPrimary)
            Text(subtitle)
                .font(.footnote)
                .foregroundStyle(palette.textSecondary)
        }
        .glassCard()
    }

    private func planCard(palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 14) {
            Text("今日计划")
                .font(.headline)
                .foregroundStyle(palette.textPrimary)
            planRow(title: "计划上床", minutes: store.settings.bedMinutes, palette: palette) {
                showBedPlan = true
            }
            Divider().opacity(0.4)
            planRow(title: "计划放下手机", minutes: store.settings.phoneMinutes, palette: palette) {
                showPhonePlan = true
            }
        }
        .glassCard()
    }

    private func planRow(title: String, minutes: Int, palette: Palette, action: @escaping () -> Void) -> some View {
        HStack {
            Text(title)
                .font(.subheadline)
                .foregroundStyle(palette.textSecondary)
            Spacer()
            Button(action: action) {
                Text(TimeText.hm(minutes: minutes))
                    .font(.title3.weight(.semibold).monospacedDigit())
                    .foregroundStyle(palette.accent)
                    .padding(.vertical, 2)
                    .padding(.horizontal, 4)
            }
            .buttonStyle(.plain)
        }
    }

    private func checkInSection(record: SleepRecord?, palette: Palette) -> some View {
        VStack(spacing: 12) {
            checkInRow(
                kind: .bed,
                time: record?.bedTime,
                palette: palette,
                onEdit: { editBed = true }
            )
            checkInRow(
                kind: .phone,
                time: record?.phoneDownTime,
                palette: palette,
                onEdit: { editPhone = true }
            )
        }
    }

    private func checkInRow(kind: ReminderKind, time: Date?, palette: Palette, onEdit: @escaping () -> Void) -> some View {
        let checked = time != nil
        let mainTitle = kind == .bed ? "我已经上床了" : "我准备放下手机了"
        return HStack(spacing: 10) {
            Button {
                store.toggleCheckIn(kind)
                if kind == .bed {
                    Task { await LiveActivityManager.shared.endAll() }
                }
            } label: {
                VStack(spacing: 2) {
                    if let time {
                        Text("\(kind == .bed ? "已上床" : "已放下手机") · \(TimeText.hm(time))")
                            .font(.headline)
                    } else {
                        Text(mainTitle)
                            .font(.headline)
                    }
                    Text(checked ? "再点取消" : "点击打卡，记录此刻")
                        .font(.caption2)
                        .opacity(0.8)
                }
            }
            .buttonStyle(GlassButtonStyle(emphasized: !checked))

            if checked {
                Button("修改", action: onEdit)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(palette.accent)
                    .padding(.horizontal, 16)
                    .frame(maxHeight: .infinity)
                    .background(
                        RoundedRectangle(cornerRadius: 22, style: .continuous)
                            .fill(Color.white.opacity(colorScheme == .dark ? 0.10 : 0.62))
                    )
            }
        }
        .fixedSize(horizontal: false, vertical: true)
    }

    private func goodnightCard(record: SleepRecord?, palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("今天辛苦了，晚安。")
                .font(.title3.bold())
                .foregroundStyle(palette.textPrimary)
            Text(record?.phoneDownTime != nil ? "今晚的打卡都已完成，好梦。" : "上床打卡已完成，今天打卡成功，好梦。")
                .font(.footnote)
                .foregroundStyle(palette.textSecondary)
        }
        .glassCard()
    }
}
