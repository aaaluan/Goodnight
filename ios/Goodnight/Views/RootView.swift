import SwiftUI

enum AppTab: String, CaseIterable, Identifiable {
    case home
    case history
    case stats
    case settings

    var id: String { rawValue }

    var title: String {
        switch self {
        case .home: return "首页"
        case .history: return "历史"
        case .stats: return "统计"
        case .settings: return "设置"
        }
    }

    var icon: String {
        switch self {
        case .home: return "house.fill"
        case .history: return "calendar"
        case .stats: return "chart.bar.fill"
        case .settings: return "gearshape.fill"
        }
    }
}

struct RootView: View {
    @EnvironmentObject private var store: GoodnightStore
    @EnvironmentObject private var notifications: NotificationManager
    @EnvironmentObject private var poems: PoemStore
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.scenePhase) private var scenePhase

    @State private var showSplash = true
    @State private var splashChromeLight = true

    var body: some View {
        let palette = Palette.of(colorScheme)
        ZStack(alignment: .bottom) {
            LinearGradient(
                colors: [palette.backgroundTop, palette.backgroundBottom],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            Group {
                switch store.selectedTab {
                case .home: HomeView()
                case .history: HistoryView()
                case .stats: StatsView()
                case .settings: SettingsView()
                }
            }
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            FloatingTabBar(selection: $store.selectedTab)
                .frame(maxWidth: 560)

            if showSplash {
                PoemSplashView(
                    poem: poems.poem,
                    onFinished: { showSplash = false },
                    onExitStarted: { splashChromeLight = false }
                )
                .zIndex(10)
            }
        }
        .dynamicTypeSize(.xSmall ... .xxxLarge)
        .preferredColorScheme(splashChromeLight && showSplash ? .light : store.settings.theme.colorScheme)
        .onReceive(NotificationCenter.default.publisher(for: .goodnightOpenHome)) { _ in
            showSplash = false
            withAnimation(.easeInOut(duration: 0.2)) {
                store.selectedTab = .home
            }
        }
        .onOpenURL { url in
            if url.scheme == "goodnight" {
                showSplash = false
                store.selectedTab = .home
            }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                notifications.refreshStatus()
                notifications.reschedule()
                poems.refresh()
            }
        }
        .onReceive(NotificationCenter.default.publisher(for: .NSCalendarDayChanged)) { _ in
            poems.refresh()
        }
    }
}

struct FloatingTabBar: View {
    @Binding var selection: AppTab
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let palette = Palette.of(colorScheme)
        HStack(spacing: 4) {
            ForEach(AppTab.allCases) { tab in
                Button {
                    withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
                        selection = tab
                    }
                } label: {
                    VStack(spacing: 4) {
                        Image(systemName: tab.icon)
                            .font(.system(size: 18, weight: .semibold))
                        Text(tab.title)
                            .font(.caption2.weight(.semibold))
                    }
                    .foregroundStyle(selection == tab ? palette.accent : palette.textSecondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background {
                        if selection == tab {
                            Capsule().fill(palette.accent.opacity(0.16))
                        }
                    }
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 6)
        .background(.ultraThinMaterial, in: Capsule())
        .overlay(Capsule().stroke(palette.stroke, lineWidth: 1))
        .shadow(color: Color.black.opacity(0.12), radius: 16, x: 0, y: 8)
        .padding(.horizontal, 22)
        .padding(.bottom, 8)
    }
}
