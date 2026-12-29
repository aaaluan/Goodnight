import SwiftUI

private struct DaySelection: Identifiable {
    let id: String
}

struct HistoryView: View {
    @EnvironmentObject private var store: GoodnightStore
    @Environment(\.colorScheme) private var colorScheme
    @State private var monthAnchor: Date = Date()
    @State private var selectedDay: DaySelection? = nil

    private let calendar = Calendar.current
    private let weekdayShort = ["一", "二", "三", "四", "五", "六", "日"]

    var body: some View {
        let palette = Palette.of(colorScheme)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("历史记录")
                        .font(.largeTitle.bold())
                        .foregroundStyle(palette.textPrimary)
                    Text("轻点日期，查看当天的上床与放下手机时间")
                        .font(.footnote)
                        .foregroundStyle(palette.textSecondary)
                }
                calendarCard(palette: palette)
                legend(palette: palette)
                if store.records.isEmpty {
                    Text("还没有打卡记录。回到首页完成今晚的打卡，这里就会出现你的第一条记录。")
                        .font(.footnote)
                        .foregroundStyle(palette.textSecondary)
                        .padding(.top, 4)
                }
            }
            .padding(.horizontal, 20)
            .padding(.top, 8)
            .padding(.bottom, 120)
        }
        .sheet(item: $selectedDay) { selection in
            DayDetailSheet(dayKey: selection.id)
                .environmentObject(store)
        }
    }

    private var displayedMonthStart: Date {
        startOfMonth(monthAnchor)
    }

    private var currentMonthStart: Date {
        startOfMonth(Date())
    }

    private var earliestMonthStart: Date {
        let earliestKey = store.records.keys.min() ?? store.settings.firstUseDay
        if let earliestKey, let date = SleepDay.date(fromKey: earliestKey) {
            return startOfMonth(date)
        }
        return currentMonthStart
    }

    private func startOfMonth(_ date: Date) -> Date {
        let c = calendar.dateComponents([.year, .month], from: date)
        return calendar.date(from: c) ?? date
    }

    private func monthTitle(_ date: Date) -> String {
        let c = calendar.dateComponents([.year, .month], from: date)
        return "\(c.year ?? 0)年\(c.month ?? 0)月"
    }

    private func monthSummary(palette: Palette) -> String {
        let prefix = String(SleepDay.dayString(displayedMonthStart).prefix(7))
        let monthRecords = store.records.values.filter { $0.sleepDay.hasPrefix(prefix) }
        let success = monthRecords.filter { $0.isSuccess }.count
        let partial = monthRecords.filter { !$0.isSuccess && $0.phoneDownTime != nil }.count
        if success == 0 && partial == 0 { return "这个月还没有打卡记录" }
        if partial == 0 { return "打卡成功 \(success) 天" }
        if success == 0 { return "部分记录 \(partial) 天" }
        return "打卡成功 \(success) 天 · 部分 \(partial) 天"
    }

    private var monthCells: [Date?] {
        let start = displayedMonthStart
        guard let range = calendar.range(of: .day, in: .month, for: start) else { return [] }
        let weekday = calendar.component(.weekday, from: start)
        let leading = (weekday + 5) % 7
        var cells: [Date?] = Array(repeating: nil, count: leading)
        for day in range {
            if let date = calendar.date(byAdding: .day, value: day - 1, to: start) {
                cells.append(date)
            }
        }
        return cells
    }

    private func calendarCard(palette: Palette) -> some View {
        let cells = monthCells
        let columns = Array(repeating: GridItem(.flexible(), spacing: 4), count: 7)
        let canGoBack = displayedMonthStart > earliestMonthStart
        let isCurrentMonth = displayedMonthStart == currentMonthStart

        return VStack(alignment: .leading, spacing: 14) {
            HStack {
                Button {
                    shiftMonth(-1)
                } label: {
                    Image(systemName: "chevron.left")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(canGoBack ? palette.textPrimary : palette.textSecondary.opacity(0.4))
                        .frame(width: 34, height: 34)
                }
                .buttonStyle(.plain)
                .disabled(!canGoBack)
                .accessibilityLabel("上个月")

                Spacer()
                Text(monthTitle(displayedMonthStart))
                    .font(.headline)
                    .foregroundStyle(palette.textPrimary)
                Spacer()

                Button {
                    shiftMonth(1)
                } label: {
                    Image(systemName: "chevron.right")
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(isCurrentMonth ? palette.textSecondary.opacity(0.4) : palette.textPrimary)
                        .frame(width: 34, height: 34)
                }
                .buttonStyle(.plain)
                .disabled(isCurrentMonth)
                .accessibilityLabel("下个月")
            }

            Text(monthSummary(palette: palette))
                .font(.footnote)
                .foregroundStyle(palette.textSecondary)

            LazyVGrid(columns: columns, spacing: 8) {
                ForEach(weekdayShort, id: \.self) { label in
                    Text(label)
                        .font(.caption2)
                        .foregroundStyle(palette.textSecondary)
                        .frame(maxWidth: .infinity)
                }
                ForEach(Array(cells.enumerated()), id: \.offset) { _, day in
                    dayCell(day, palette: palette)
                }
            }

            if !isCurrentMonth {
                Button("回到本月") {
                    withAnimation(.easeInOut(duration: 0.2)) {
                        monthAnchor = Date()
                    }
                }
                .font(.footnote.weight(.semibold))
                .foregroundStyle(palette.accent)
                .frame(maxWidth: .infinity)
                .buttonStyle(.plain)
            }
        }
        .glassCard()
    }

    private func shiftMonth(_ delta: Int) {
        if let next = calendar.date(byAdding: .month, value: delta, to: displayedMonthStart) {
            withAnimation(.easeInOut(duration: 0.2)) {
                monthAnchor = next
            }
        }
    }

    @ViewBuilder
    private func dayCell(_ day: Date?, palette: Palette) -> some View {
        if let day {
            let key = SleepDay.dayString(day)
            let record = store.records[key]
            let isFuture = calendar.startOfDay(for: day) > calendar.startOfDay(for: Date())
            let isToday = calendar.isDateInToday(day)
            let dayNumber = calendar.component(.day, from: day)
            let isSuccess = record?.isSuccess == true
            let isPartial = record?.phoneDownTime != nil && !isSuccess

            Button {
                selectedDay = DaySelection(id: key)
            } label: {
                ZStack {
                    if isSuccess {
                        Circle().fill(palette.accent)
                    } else if isPartial {
                        Circle().stroke(palette.accent, lineWidth: 1.5)
                    }
                    if isToday {
                        Circle()
                            .stroke(palette.accent.opacity(isSuccess ? 0.9 : 0.8), lineWidth: 1.5)
                            .padding(-3)
                    }
                    Text("\(dayNumber)")
                        .font(.subheadline.weight(isSuccess ? .semibold : .regular))
                        .foregroundStyle(isSuccess ? Color.white : palette.textPrimary)
                }
                .frame(width: 36, height: 36)
                .frame(maxWidth: .infinity)
                .opacity(isFuture ? 0.3 : 1)
            }
            .buttonStyle(.plain)
            .disabled(isFuture)
        } else {
            Color.clear
                .frame(height: 36)
                .frame(maxWidth: .infinity)
        }
    }

    private func legend(palette: Palette) -> some View {
        HStack(spacing: 18) {
            legendItem(label: "打卡成功", palette: palette) {
                Circle().fill(palette.accent).frame(width: 12, height: 12)
            }
            legendItem(label: "部分打卡", palette: palette) {
                Circle().stroke(palette.accent, lineWidth: 1.5).frame(width: 12, height: 12)
            }
            legendItem(label: "未打卡", palette: palette) {
                Circle().fill(palette.textSecondary.opacity(0.25)).frame(width: 12, height: 12)
            }
            Spacer()
        }
        .padding(.horizontal, 6)
    }

    private func legendItem<Mark: View>(label: String, palette: Palette, @ViewBuilder mark: () -> Mark) -> some View {
        HStack(spacing: 6) {
            mark()
            Text(label)
                .font(.caption2)
                .foregroundStyle(palette.textSecondary)
        }
    }
}

private struct DayDetailSheet: View {
    let dayKey: String

    @EnvironmentObject private var store: GoodnightStore
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.dismiss) private var dismiss

    @State private var editingKind: ReminderKind? = nil
    @State private var confirmDelete = false

    var body: some View {
        let palette = Palette.of(colorScheme)
        let record = store.records[dayKey]
        let statusInfo = statusInfo(for: record, palette: palette)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(TimeText.fullDay(dayKey))
                            .font(.headline)
                            .foregroundStyle(palette.textPrimary)
                        Text(statusInfo.text)
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(statusInfo.color)
                            .padding(.horizontal, 10)
                            .padding(.vertical, 4)
                            .background(Capsule().fill(statusInfo.color.opacity(0.15)))
                    }

                    if record == nil {
                        Text("这一天还没有记录，点击下方时间即可补录。")
                            .font(.footnote)
                            .foregroundStyle(palette.textSecondary)
                    }

                    timeRow(kind: .bed, time: record?.bedTime, palette: palette)
                    timeRow(kind: .phone, time: record?.phoneDownTime, palette: palette)

                    Text("点击时间即可修改或补录；只要完成了上床打卡就算当天打卡成功，计入连续天数。")
                        .font(.caption)
                        .foregroundStyle(palette.textSecondary)

                    if record != nil {
                        Button(role: .destructive) {
                            confirmDelete = true
                        } label: {
                            Text("删除")
                                .font(.subheadline.weight(.semibold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 12)
                        }
                        .buttonStyle(.plain)
                        .foregroundStyle(Color.red)
                        .background(
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .fill(Color.red.opacity(0.08))
                        )
                    }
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
            .navigationTitle("当天打卡记录")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("完成") { dismiss() }
                }
            }
        }
        .presentationDetents([.medium, .large])
        .sheet(item: $editingKind) { kind in
            TimeEditSheet(
                title: kind == .bed ? "选择上床时间" : "选择放下手机时间",
                initialMinutes: TimeText.minutesOfDay(timeFor(kind, record: record) ?? Date())
            ) { minutes in
                store.setTime(kind, minutes: minutes, for: dayKey)
            }
        }
        .confirmationDialog("删除这条记录？", isPresented: $confirmDelete, titleVisibility: .visible) {
            Button("删除", role: .destructive) {
                store.deleteRecord(dayKey)
                dismiss()
            }
            Button("取消", role: .cancel) {}
        } message: {
            Text("将删除 \(TimeText.fullDay(dayKey)) 的打卡记录，删除后无法恢复。")
        }
    }

    private func statusInfo(for record: SleepRecord?, palette: Palette) -> (text: String, color: Color) {
        if record?.isSuccess == true {
            return (record?.phoneDownTime != nil ? "完整打卡" : "打卡成功", palette.success)
        }
        if record?.phoneDownTime != nil {
            return ("部分打卡", palette.accent)
        }
        return ("未打卡", palette.textSecondary)
    }

    private func timeFor(_ kind: ReminderKind, record: SleepRecord?) -> Date? {
        kind == .bed ? record?.bedTime : record?.phoneDownTime
    }

    private func timeRow(kind: ReminderKind, time: Date?, palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(kind == .bed ? "上床时间" : "放下手机时间")
                .font(.footnote)
                .foregroundStyle(palette.textSecondary)
            HStack(spacing: 10) {
                Button {
                    editingKind = kind
                } label: {
                    HStack(spacing: 6) {
                        Text(time.map { TimeText.hm($0) } ?? "未记录")
                            .font(.title3.weight(.semibold).monospacedDigit())
                            .foregroundStyle(time == nil ? palette.textSecondary : palette.textPrimary)
                        Image(systemName: "pencil")
                            .font(.caption)
                            .foregroundStyle(palette.accent)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .fill(palette.card)
                    )
                }
                .buttonStyle(.plain)

                if time != nil {
                    Button("清除") {
                        store.clearTime(kind, for: dayKey)
                    }
                    .font(.footnote)
                    .foregroundStyle(.red)
                    .buttonStyle(.plain)
                }
                Spacer()
            }
        }
    }
}
