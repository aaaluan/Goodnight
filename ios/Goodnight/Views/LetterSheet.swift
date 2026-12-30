import SwiftUI

/// The hidden letter behind the 「好眠」 seal: parchment, ink-brush serif text and the same red
/// seal as the launch scroll. Always rendered light, even in dark mode, like the splash.
struct LetterSheet: View {
    @Environment(\.dismiss) private var dismiss

    private let paperTop = Color(red: 248.0 / 255.0, green: 240.0 / 255.0, blue: 224.0 / 255.0)
    private let paperMid = Color(red: 241.0 / 255.0, green: 228.0 / 255.0, blue: 200.0 / 255.0)
    private let paperBottom = Color(red: 230.0 / 255.0, green: 211.0 / 255.0, blue: 174.0 / 255.0)
    private let ink = Color(red: 46.0 / 255.0, green: 39.0 / 255.0, blue: 33.0 / 255.0)
    private let inkSoft = Color(red: 110.0 / 255.0, green: 95.0 / 255.0, blue: 80.0 / 255.0)
    private let accent = Color(red: 168.0 / 255.0, green: 58.0 / 255.0, blue: 42.0 / 255.0)

    var body: some View {
        ZStack {
            LinearGradient(colors: [paperTop, paperMid, paperBottom], startPoint: .top, endPoint: .bottom)
                .ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .center) {
                        Text("一封信")
                            .font(.system(.footnote, design: .serif))
                            .tracking(4)
                            .foregroundStyle(inkSoft)
                        Spacer()
                        SealBadge()
                    }
                    .padding(.bottom, 16)
                    Text(Letter.recipient)
                        .font(.system(.title3, design: .serif).weight(.semibold))
                        .foregroundStyle(ink)
                        .padding(.bottom, 12)
                    Rectangle()
                        .fill(ink.opacity(0.14))
                        .frame(height: 1)
                        .padding(.bottom, 16)
                    Text(Letter.body)
                        .font(.system(.body, design: .serif))
                        .lineSpacing(9)
                        .foregroundStyle(ink)
                        .padding(.bottom, 16)
                    Text(Letter.wish)
                        .font(.system(.body, design: .serif).weight(.semibold))
                        .lineSpacing(9)
                        .foregroundStyle(ink)
                        .padding(.bottom, 20)
                    VStack(alignment: .trailing, spacing: 0) {
                        Text(Letter.signature)
                            .font(.system(.headline, design: .serif))
                            .foregroundStyle(ink)
                        Text(Letter.dateText)
                            .font(.system(.footnote, design: .serif))
                            .foregroundStyle(inkSoft)
                            .padding(.top, 4)
                        SealBadge()
                            .padding(.top, 12)
                    }
                    .frame(maxWidth: .infinity, alignment: .trailing)
                    Button {
                        dismiss()
                    } label: {
                        Text("收起")
                            .font(.system(.subheadline, design: .serif).weight(.semibold))
                            .tracking(2)
                            .foregroundStyle(accent)
                            .padding(.horizontal, 30)
                            .padding(.vertical, 10)
                            .background(Capsule().fill(accent.opacity(0.10)))
                    }
                    .buttonStyle(.plain)
                    .frame(maxWidth: .infinity)
                    .padding(.top, 18)
                }
                .padding(.horizontal, 24)
                .padding(.top, 26)
                .padding(.bottom, 30)
            }
        }
        .presentationDetents([.large])
        .presentationDragIndicator(.visible)
        .preferredColorScheme(.light)
    }
}
