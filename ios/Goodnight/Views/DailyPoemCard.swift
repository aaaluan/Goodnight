import SwiftUI
import UIKit

enum PoemSealStyle {
    static let red = Color(red: 168.0 / 255.0, green: 58.0 / 255.0, blue: 42.0 / 255.0)
    static let cream = Color(red: 251.0 / 255.0, green: 240.0 / 255.0, blue: 218.0 / 255.0)
}

/// The red 「好眠」 seal shared by the daily poem card, the splash stamp and the hidden letter.
struct SealBadge: View {
    var width: CGFloat = 24
    var height: CGFloat = 34

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 5, style: .continuous)
        Text("好\n眠")
            .font(.system(size: 9, weight: .bold, design: .serif))
            .multilineTextAlignment(.center)
            .lineSpacing(1.5)
            .foregroundStyle(PoemSealStyle.cream)
            .frame(width: width, height: height)
            .background(PoemSealStyle.red, in: shape)
            .overlay(shape.strokeBorder(PoemSealStyle.cream.opacity(0.85), lineWidth: 1))
    }
}

/// Today's poem on the Home page, kept in the same vertical right-to-left layout as the launch
/// splash so the poem just seen on the splash stays on the page. Long-pressing the 「好眠」 seal
/// reveals a hidden letter.
struct DailyPoemCard: View {
    let poem: Poem

    @Environment(\.colorScheme) private var colorScheme
    @State private var showLetter = false

    var body: some View {
        let palette = Palette.of(colorScheme)
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .center, spacing: 0) {
                Text("今日诗词")
                    .font(.footnote.weight(.medium))
                    .tracking(2)
                    .foregroundStyle(palette.textSecondary)
                Spacer(minLength: 8)
                sealButton
            }
            PoemColumnsView(poem: poem)
                .padding(.top, 8)
            Text("\(poem.dynasty)·\(poem.author)《\(poem.title)》")
                .font(.system(.footnote, design: .serif))
                .foregroundStyle(palette.textSecondary)
                .frame(maxWidth: .infinity, alignment: .trailing)
                .padding(.top, 12)
        }
        .glassCard()
        .sheet(isPresented: $showLetter) {
            LetterSheet()
        }
    }

    // The seal stays 24x34pt but its touch target is widened so a long press is easy to land.
    private var sealButton: some View {
        SealBadge()
            .frame(width: 44, height: 38, alignment: .trailing)
            .contentShape(Rectangle())
            .onLongPressGesture(minimumDuration: 0.45) {
                UIImpactFeedbackGenerator(style: .light).impactOccurred()
                showLetter = true
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("好眠印章")
            .accessibilityHint("长按查看一封信")
            .accessibilityAddTraits(.isButton)
            .accessibilityAction(named: "查看一封信") {
                showLetter = true
            }
    }
}

private struct PoemColumnsView: View {
    let poem: Poem

    @Environment(\.colorScheme) private var colorScheme
    @ScaledMetric(relativeTo: .body) private var baseFont: CGFloat = 17

    private let colGap: CGFloat = 8

    var body: some View {
        let palette = Palette.of(colorScheme)
        let lines = poem.lines
        let columns = lines.count
        let maxChars = lines.map(\.count).max() ?? 0
        let naturalW = CGFloat(columns) * baseFont * 1.08 + CGFloat(max(0, columns - 1)) * colGap
        GeometryReader { geo in
            let scale = min(1, geo.size.width / max(naturalW, 1))
            let font = baseFont * scale
            let gap = colGap * scale
            HStack(alignment: .top, spacing: 0) {
                ForEach(Array(stride(from: columns - 1, through: 0, by: -1)), id: \.self) { lineIdx in
                    VStack(spacing: 0) {
                        ForEach(Array(lines[lineIdx].enumerated()), id: \.offset) { _, ch in
                            Text(String(ch))
                                .font(.system(size: font, weight: .medium, design: .serif))
                                .foregroundStyle(palette.textPrimary)
                                .frame(width: font * 1.08, height: font * 1.34)
                        }
                    }
                    if lineIdx > 0 {
                        Color.clear.frame(width: gap)
                    }
                }
            }
            .frame(width: geo.size.width, height: geo.size.height, alignment: .center)
        }
        .frame(height: CGFloat(maxChars) * baseFont * 1.34)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(poem.title)，\(poem.authorLine)，\(lines.joined(separator: "，"))")
    }
}
