import ActivityKit
import SwiftUI
import WidgetKit

private let gnAccent = Color(red: 0.69, green: 0.54, blue: 0.41)
private let gnBackground = Color(red: 0.98, green: 0.95, blue: 0.91)

struct ReminderLiveActivity: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: ReminderActivityAttributes.self) { context in
            HStack(alignment: .top, spacing: 12) {
                Image(systemName: "moon.stars.fill")
                    .font(.title2)
                    .foregroundStyle(gnAccent)
                VStack(alignment: .leading, spacing: 4) {
                    HStack(spacing: 6) {
                        Text(context.state.title)
                            .font(.headline)
                        if context.state.isPreview {
                            Text("预览")
                                .font(.caption2.weight(.semibold))
                                .padding(.horizontal, 6)
                                .padding(.vertical, 2)
                                .background(Capsule().fill(gnAccent.opacity(0.2)))
                        }
                    }
                    Text(context.state.message)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .multilineTextAlignment(.leading)
                    Text(context.state.timeText)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                Spacer(minLength: 0)
            }
            .padding(16)
            .activityBackgroundTint(gnBackground)
            .activitySystemActionForegroundColor(gnAccent)
            .widgetURL(URL(string: "goodnight://home"))
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    Image(systemName: "moon.stars.fill")
                        .font(.title3)
                        .foregroundStyle(gnAccent)
                        .padding(.leading, 6)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    Text(context.state.timeText)
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .padding(.trailing, 6)
                }
                DynamicIslandExpandedRegion(.center) {
                    Text(context.state.title)
                        .font(.headline)
                        .lineLimit(1)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    Text(context.state.message)
                        .font(.subheadline)
                        .multilineTextAlignment(.leading)
                        .padding(.horizontal, 4)
                }
            } compactLeading: {
                Image(systemName: "moon.stars.fill")
                    .foregroundStyle(gnAccent)
            } compactTrailing: {
                Text(compactLabel(context.state))
                    .font(.caption2.weight(.semibold))
            } minimal: {
                Image(systemName: "moon.stars.fill")
                    .foregroundStyle(gnAccent)
            }
            .widgetURL(URL(string: "goodnight://home"))
            .keylineTint(gnAccent)
        }
    }

    private func compactLabel(_ state: ReminderActivityAttributes.ContentState) -> String {
        if state.isPreview { return "预览" }
        return state.kind == "bed" ? "上床" : "手机"
    }
}
