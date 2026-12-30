import SwiftUI

private let festivalRed = Color(red: 0.80, green: 0.36, blue: 0.28)

private enum HistorySheet: Identifiable {
    case day(String)
    case monthPicker

    var id: String {
        switch self {
        case .day(let key): return "day-\(key)"
        case .monthPicker: return "month-picker"
        }
    }
}

struct HistoryView: View {
    @EnvironmentObject private var store: GoodnightStore
    @Environment(\.colorScheme) private var colorScheme

    @State private var displayedMonth = YearMonth(date: Date())
    @State private var activeSheet: HistorySheet? = nil

    private let calendar = Calendar.current
    private let weekdayShort = ["一", "二", "三", "四", "五", "六", "日"]
    private static let earliestMonth = YearMonth(year: 2000, month: 1)
    private static let latestMonth = YearMonth(year: 2099, month: 12)

    var body: some View {
        let palette = Palette.of(colorScheme)
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("历史记录")
                        .font(.largeTitle.bold())
                        .foregroundStyle(palette.textPrimary)
                    Text("轻点日期查看或补录，轻点年月可跨年查看任意月份")
                        .font(.footnote)
                        .foregroundStyle(palette.textSecondary)
                }
                calendarCard(palette: palette)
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
        .sheet(item: $activeSheet) { sheet in
            switch sheet {
            case .day(let key):
                DayDetailSheet(dayKey: key)
                    .environmentObject(store)
            case .monthPicker:
                MonthPickerSheet(
                    initialMonth: clamped(displayedMonth),
                    currentMonth: YearMonth(date: Date()),
                    recordMonths: recordMonths,
                    onSelect: { picked in
                        displayedMonth = picked
                        activeSheet = nil
                    },
                    onCancel: { activeSheet = nil }
                )
            }
        }
    }

    private func clamped(_ month: YearMonth) -> YearMonth {
        min(max(month, Self.earliestMonth), Self.latestMonth)
    }

    private var recordMonths: [YearMonth: Int] {
        var counts: [YearMonth: Int] = [:]
        for key in store.records.keys {
            let parts = key.split(separator: "-").compactMap { Int($0) }
            guard parts.count == 3 else { continue }
            counts[YearMonth(year: parts[0], month: parts[1]), default: 0] += 1
        }
        return counts
    }

    private func monthCells(_ month: YearMonth) -> [Int?] {
        guard let first = calendar.date(from: DateComponents(year: month.year, month: month.month, day: 1, hour: 12)) else {
            return []
        }
        let weekday = calendar.component(.weekday, from: first)
        let leading = (weekday + 5) % 7
        let dayCount = calendar.range(of: .day, in: .month, for: first)?.count
            ?? ChineseCalendar.daysInMonth(year: month.year, month: month.month)
        var cells: [Int?] = Array(repeating: nil, count: leading)
        for day in 1...dayCount {
            cells.append(day)
        }
        return cells
    }

    private func summaryText(success: Int, partial: Int, isFutureMonth: Bool) -> String {
        if success == 0 && partial == 0 {
            return isFutureMonth ? "未来月份 · 仅供查看节日与节气" : "这个月还没有打卡记录"
        }
        if partial == 0 { return "打卡成功 \(success) 天" }
        if success == 0 { return "部分记录 \(partial) 天" }
        return "打卡成功 \(success) 天 · 部分 \(partial) 天"
    }

    private func calendarCard(palette: Palette) -> some View {
        let month = clamped(displayedMonth)
        let today = Date()
        let currentMonth = YearMonth(date: today, calendar: calendar)
        let prefix = String(format: "%04d-%02d", month.year, month.month)
        let monthRecords = store.records.filter { $0.key.hasPrefix(prefix) }.map(\.value)
        let successCount = monthRecords.filter { $0.isSuccess }.count
        let partialCount = monthRecords.filter { !$0.isSuccess && $0.phoneDownTime != nil }.count
        let occasions = ChineseCalendar.occasionsInMonth(year: month.year, month: month.month)
        var occasionByDay: [Int: Occasion] = [:]
        for item in occasions where occasionByDay[item.day] == nil {
            occasionByDay[item.day] = item.occasion
        }
        let cells = monthCells(month)
        let columns = Array(repeating: GridItem(.flexible(), spacing: 4), count: 7)

        return VStack(alignment: .leading, spacing: 12) {
            HStack {
                monthNavButton(
                    systemName: "chevron.left",
                    label: "上个月",
                    enabled: month > Self.earliestMonth,
                    palette: palette
                ) {
                    shiftMonth(-1, from: month)
                }
                Spacer()
                Button {
                    activeSheet = .monthPicker
                } label: {
                    HStack(spacing: 2) {
                        Text(month.title)
                            .font(.title3.weight(.semibold))
                            .foregroundStyle(palette.textPrimary)
                        Image(systemName: "chevron.down")
                            .font(.footnote.weight(.semibold))
                            .foregroundStyle(palette.textSecondary)
                    }
                    .padding(.vertical, 4)
                    .padding(.horizontal, 8)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel("选择年月，当前 \(month.year)年\(month.month)月")
                Spacer()
                monthNavButton(
                    systemName: "chevron.right",
                    label: "下个月",
                    enabled: month < Self.latestMonth,
                    palette: palette
                ) {
                    shiftMonth(1, from: month)
                }
            }

            Text(summaryText(success: successCount, partial: partialCount, isFutureMonth: month > currentMonth))
                .font(.footnote)
                .foregroundStyle(palette.textSecondary)

            LazyVGrid(columns: columns, spacing: 6) {
                ForEach(weekdayShort, id: \.self) { label in
                    Text(label)
                        .font(.caption2)
                        .foregroundStyle(palette.textSecondary)
                        .frame(maxWidth: .infinity)
                }
                ForEach(Array(cells.enumerated()), id: \.offset) { _, day in
                    if let day {
                        dayCell(day: day, month: month, today: today, occasion: occasionByDay[day], palette: palette)
                    } else {
                        Color.clear
                            .frame(height: 48)
                            .frame(maxWidth: .infinity)
                    }
                }
            }

            legend(palette: palette)

            if !occasions.isEmpty {
                occasionChips(occasions: occasions, month: month, palette: palette)
            }

            if month != currentMonth {
                Button("回到本月") {
                    withAnimation(.easeInOut(duration: 0.2)) {
                        displayedMonth = currentMonth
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

    private func monthNavButton(
        systemName: String,
        label: String,
        enabled: Bool,
        palette: Palette,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemName)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(enabled ? palette.textPrimary : palette.textSecondary.opacity(0.4))
                .frame(width: 34, height: 34)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
    }

    private func shiftMonth(_ delta: Int, from month: YearMonth) {
        let next = clamped(month.adding(months: delta))
        guard next != month else { return }
        withAnimation(.easeInOut(duration: 0.2)) {
            displayedMonth = next
        }
    }

    private func dayCell(day: Int, month: YearMonth, today: Date, occasion: Occasion?, palette: Palette) -> some View {
        let date = calendar.date(from: DateComponents(year: month.year, month: month.month, day: day, hour: 12)) ?? today
        let key = SleepDay.dayString(date, calendar: calendar)
        let record = store.records[key]
        let isFuture = calendar.startOfDay(for: date) > calendar.startOfDay(for: today)
        let isToday = calendar.isDate(date, inSameDayAs: today)
        let isSuccess = record?.isSuccess == true
        let isPartial = record?.phoneDownTime != nil && !isSuccess
        let statusLabel = isSuccess ? "打卡成功" : isPartial ? "部分打卡" : isFuture ? "未到" : "未打卡"
        let isFestival = occasion?.kind == .festival
        let occasionColor: Color = isFestival ? festivalRed : palette.success
        let dayColor: Color
        if isSuccess {
            dayColor = Color.white
        } else if isFuture {
            dayColor = palette.textSecondary.opacity(0.35)
        } else if isPartial || isToday {
            dayColor = palette.accent
        } else {
            dayColor = palette.textSecondary
        }

        return Button {
            activeSheet = .day(key)
        } label: {
            VStack(spacing: 1) {
                ZStack {
                    if isSuccess {
                        Circle().fill(palette.accent)
                    } else if isPartial {
                        Circle().fill(palette.accent.opacity(0.16))
                        Circle().stroke(palette.accent.opacity(0.5), lineWidth: 1)
                    }
                    if isToday {
                        Circle()
                            .stroke(palette.accent, lineWidth: 1.5)
                            .padding(-3)
                    }
                    Text("\(day)")
                        .font(.subheadline.weight(isSuccess || isPartial || isToday ? .semibold : .regular))
                        .foregroundStyle(dayColor)
                }
                .frame(width: 30, height: 30)
                Text(occasion?.shortName ?? " ")
                    .font(.system(size: 9, weight: isFestival ? .semibold : .medium))
                    .foregroundStyle(occasion == nil ? Color.clear : occasionColor)
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(isFuture)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(cellLabel(month: month, day: day, occasion: occasion, status: statusLabel))
    }

    private func cellLabel(month: YearMonth, day: Int, occasion: Occasion?, status: String) -> String {
        var label = "\(month.month)月\(day)日"
        if let occasion { label += "，\(occasion.name)" }
        label += "，\(status)"
        return label
    }

    private func legend(palette: Palette) -> some View {
        FlowLayout(horizontalSpacing: 14, verticalSpacing: 4) {
            legendItem(label: "打卡成功", palette: palette) {
                Circle().fill(palette.accent).frame(width: 11, height: 11)
            }
            legendItem(label: "部分打卡", palette: palette) {
                Circle()
                    .fill(palette.accent.opacity(0.16))
                    .overlay(Circle().stroke(palette.accent.opacity(0.5), lineWidth: 1))
                    .frame(width: 11, height: 11)
            }
            legendItem(label: "未打卡", palette: palette) {
                Circle().fill(palette.textSecondary.opacity(0.25)).frame(width: 11, height: 11)
            }
            legendItem(label: "今天", palette: palette) {
                Circle().stroke(palette.accent, lineWidth: 1.5).frame(width: 11, height: 11)
            }
        }
    }

    private func legendItem<Mark: View>(label: String, palette: Palette, @ViewBuilder mark: () -> Mark) -> some View {
        HStack(spacing: 5) {
            mark()
            Text(label)
                .font(.caption2)
                .foregroundStyle(palette.textSecondary)
        }
    }

    private func occasionChips(occasions: [MonthOccasion], month: YearMonth, palette: Palette) -> some View {
        FlowLayout(horizontalSpacing: 6, verticalSpacing: 6) {
            ForEach(Array(occasions.enumerated()), id: \.offset) { _, item in
                let isFestival = item.occasion.kind == .festival
                let color: Color = isFestival ? festivalRed : palette.success
                Text("\(item.day)日 \(item.occasion.name)")
                    .font(.caption.weight(isFestival ? .semibold : .medium))
                    .foregroundStyle(color)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 5)
                    .background(Capsule().fill(color.opacity(0.12)))
                    .accessibilityLabel("\(month.month)月\(item.day)日 \(item.occasion.name)")
            }
        }
    }
}

private struct MonthPickerSheet: View {
    let initialMonth: YearMonth
    let currentMonth: YearMonth
    let recordMonths: [YearMonth: Int]
    let onSelect: (YearMonth) -> Void
    let onCancel: () -> Void

    @Environment(\.colorScheme) private var colorScheme
    @State private var year: Int

    init(
        initialMonth: YearMonth,
        currentMonth: YearMonth,
        recordMonths: [YearMonth: Int],
        onSelect: @escaping (YearMonth) -> Void,
        onCancel: @escaping () -> Void
    ) {
        self.initialMonth = initialMonth
        self.currentMonth = currentMonth
        self.recordMonths = recordMonths
        self.onSelect = onSelect
        self.onCancel = onCancel
        _year = State(initialValue: initialMonth.year)
    }

    var body: some View {
        let palette = Palette.of(colorScheme)
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                Text("选择年月")
                    .font(.title2.bold())
                    .foregroundStyle(palette.textPrimary)
                Text("可跨年查看任意月份，未来月份可提前查看节日与节气")
                    .font(.footnote)
                    .foregroundStyle(palette.textSecondary)
                    .padding(.top, 4)
                HStack {
                    yearNavButton(systemName: "chevron.left", label: "上一年", enabled: year > 2000, palette: palette) {
                        withAnimation(.easeInOut(duration: 0.15)) { year -= 1 }
                    }
                    Spacer()
                    Text("\(year)年")
                        .font(.title2.weight(.semibold))
                        .foregroundStyle(palette.textPrimary)
                        .contentTransition(.numericText())
                    Spacer()
                    yearNavButton(systemName: "chevron.right", label: "下一年", enabled: year < 2099, palette: palette) {
                        withAnimation(.easeInOut(duration: 0.15)) { year += 1 }
                    }
                }
                .padding(.top, 16)
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 3), spacing: 8) {
                    ForEach(1...12, id: \.self) { monthNumber in
                        monthTile(month: YearMonth(year: year, month: monthNumber), palette: palette)
                    }
                }
                .padding(.top, 14)
                HStack {
                    Spacer()
                    Button("取消") { onCancel() }
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(palette.textSecondary)
                        .buttonStyle(.plain)
                        .padding(.vertical, 8)
                        .padding(.horizontal, 10)
                }
                .padding(.top, 8)
            }
            .padding(.horizontal, 24)
            .padding(.top, 24)
            .padding(.bottom, 14)
        }
        .presentationDetents([.fraction(0.75), .large])
        .presentationDragIndicator(.visible)
    }

    private func monthTile(month: YearMonth, palette: Palette) -> some View {
        let selected = month == initialMonth
        let current = month == currentMonth
        let future = month > currentMonth
        let recordDays = recordMonths[month] ?? 0
        let background: Color = selected
            ? palette.accent
            : (current ? palette.accent.opacity(0.14) : palette.textSecondary.opacity(0.12))
        let foreground: Color = selected
            ? Color.white
            : (current ? palette.accent : (future ? palette.textSecondary : palette.textPrimary))
        let subLabel: String? = current ? "本月" : (recordDays > 0 ? "\(recordDays) 天记录" : nil)
        let subColor: Color = selected
            ? Color.white.opacity(0.85)
            : (current ? palette.accent.opacity(0.85) : palette.textSecondary)

        return Button {
            onSelect(month)
        } label: {
            VStack(spacing: 2) {
                Text("\(month.month)月")
                    .font(.subheadline.weight(selected || current ? .semibold : .medium))
                    .foregroundStyle(foreground)
                if let subLabel {
                    Text(subLabel)
                        .font(.caption2)
                        .foregroundStyle(subColor)
                        .lineLimit(1)
                        .minimumScaleFactor(0.7)
                }
            }
            .frame(maxWidth: .infinity)
            .frame(minHeight: 60)
            .padding(.vertical, 6)
            .background(RoundedRectangle(cornerRadius: 16, style: .continuous).fill(background))
            .contentShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(tileLabel(month: month.month, current: current, future: future, recordDays: recordDays))
    }

    private func tileLabel(month: Int, current: Bool, future: Bool, recordDays: Int) -> String {
        var label = "\(month)月"
        if current {
            label += "，本月"
        } else if recordDays > 0 {
            label += "，\(recordDays) 天记录"
        } else if future {
            label += "，未来月份"
        }
        return label
    }

    private func yearNavButton(
        systemName: String,
        label: String,
        enabled: Bool,
        palette: Palette,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemName)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(enabled ? palette.textPrimary : palette.textSecondary.opacity(0.35))
                .frame(width: 36, height: 36)
                .background(Circle().fill(palette.textSecondary.opacity(enabled ? 0.14 : 0.07)))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(label)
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
        let occasions = ChineseCalendar.occasionsOf(dayKey: dayKey)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(TimeText.fullDay(dayKey))
                            .font(.headline)
                            .foregroundStyle(palette.textPrimary)
                        Text(daySubtitle(occasions: occasions))
                            .font(.footnote)
                            .foregroundStyle(palette.textSecondary)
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

    private func daySubtitle(occasions: [Occasion]) -> String {
        let todayKey = SleepDay.key(for: Date())
        let relation: String
        if dayKey == todayKey {
            relation = "今天的打卡记录"
        } else if dayKey == SleepDay.shift(todayKey, by: -1) {
            relation = "昨天的打卡记录"
        } else {
            relation = "当天的打卡记录"
        }
        let names = occasions.map(\.name).joined(separator: "、")
        return names.isEmpty ? relation : "\(names) · \(relation)"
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
