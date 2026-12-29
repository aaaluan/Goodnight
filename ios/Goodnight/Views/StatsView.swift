import SwiftUI

struct StatsView: View {
    @EnvironmentObject private var store: GoodnightStore
    @Environment(\.colorScheme) private var colorScheme
    @State private var now = Date()

    private let timer = Timer.publish(every: 60, on: .main, in: .common).autoconnect()
    private let weekdayShort = ["一", "二", "三", "四", "五", "六", "日"]

    var body: some View {
        let palette = Palette.of(colorScheme)
        let stats = StatsCalculator.compute(records: store.records, today: now)

        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("本周统计")
                    .font(.largeTitle.bold())
                    .foregroundStyle(palette.textPrimary)

                weekStrip(stats: stats, palette: palette)

                LazyVGrid(
                    columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)],
                    spacing: 12
                ) {
                    statCard(title: "打卡成功", value: "\(stats.successDays) 天", palette: palette)
                    statCard(
                        title: "平均上床",
                        value: stats.avgBedMinutes.map { StatsCalculator.formatNormalized($0) } ?? "--",
                        palette: palette
                    )
                    statCard(
                        title: "平均放下手机",
                        value: stats.avgPhoneMinutes.map { StatsCalculator.formatNormalized($0) } ?? "--",
                        palette: palette
                    )
                    statCard(
                        title: "平均间隔",
                        value: TimeText.intervalText(stats.avgIntervalMinutes),
                        palette: palette
                    )
                }

                barChart(stats: stats, palette: palette)

                Text("统计本周一至今天；平均时间已做跨午夜归一化，只记录上床或只记录放下手机的天数不计入对应平均值。")
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }
            .padding(.horizontal, 20)
            .padding(.top, 8)
            .padding(.bottom, 120)
        }
        .onReceive(timer) { now = $0 }
    }

    private func weekStrip(stats: WeeklyStats, palette: Palette) -> some View {
        let calendar = Calendar.current
        return HStack(spacing: 6) {
            ForEach(Array(stats.days.enumerated()), id: \.offset) { index, day in
                VStack(spacing: 6) {
                    Text(weekdayShort[index])
                        .font(.caption2)
                        .foregroundStyle(palette.textSecondary)
                    ZStack {
                        if day.success {
                            Circle().fill(palette.accent).frame(width: 30, height: 30)
                            Image(systemName: "checkmark")
                                .font(.caption.bold())
                                .foregroundStyle(.white)
                        } else if day.phoneMinutes != nil {
                            Circle().stroke(palette.accent, lineWidth: 1.5).frame(width: 28, height: 28)
                            Circle().fill(palette.accent.opacity(0.6)).frame(width: 8, height: 8)
                        } else {
                            Circle().fill(palette.textSecondary.opacity(0.18)).frame(width: 28, height: 28)
                        }
                        if !day.isFuture && calendar.isDateInToday(day.date) {
                            Circle()
                                .stroke(palette.accent.opacity(0.9), lineWidth: 1.5)
                                .frame(width: 36, height: 36)
                        }
                    }
                    .frame(width: 38, height: 38)
                }
                .frame(maxWidth: .infinity)
                .opacity(day.isFuture ? 0.35 : 1)
            }
        }
        .glassCard()
    }

    private func statCard(title: String, value: String, palette: Palette) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.caption)
                .foregroundStyle(palette.textSecondary)
            Text(value)
                .font(.title3.bold().monospacedDigit())
                .foregroundStyle(palette.textPrimary)
                .minimumScaleFactor(0.65)
                .lineLimit(1)
        }
        .glassCard()
    }

    private func barChart(stats: WeeklyStats, palette: Palette) -> some View {
        let values = stats.days.map { $0.intervalMinutes }
        let maxValue = max(values.compactMap { $0 }.max() ?? 0, 1)
        return VStack(alignment: .leading, spacing: 12) {
            Text("每天的间隔时长（分钟）")
                .font(.footnote)
                .foregroundStyle(palette.textSecondary)
            if values.compactMap({ $0 }).isEmpty {
                Text("同一天既记录了上床又记录了放下手机后，这里会显示两者的间隔。")
                    .font(.caption)
                    .foregroundStyle(palette.textSecondary)
            }
            HStack(alignment: .bottom, spacing: 10) {
                ForEach(0..<7, id: \.self) { index in
                    VStack(spacing: 4) {
                        Spacer(minLength: 0)
                        if let value = values[index] {
                            RoundedRectangle(cornerRadius: 6, style: .continuous)
                                .fill(palette.accent.opacity(0.85))
                                .frame(height: max(6, CGFloat(value) / CGFloat(maxValue) * 110))
                            Text("\(value)")
                                .font(.system(size: 9))
                                .foregroundStyle(palette.textSecondary)
                                .lineLimit(1)
                                .minimumScaleFactor(0.6)
                        }
                        Text(weekdayShort[index])
                            .font(.caption2)
                            .foregroundStyle(palette.textSecondary)
                    }
                    .frame(maxWidth: .infinity)
                }
            }
            .frame(height: 150, alignment: .bottom)
        }
        .glassCard()
    }
}
