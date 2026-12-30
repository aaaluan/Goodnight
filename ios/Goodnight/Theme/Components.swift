import SwiftUI

/// Minimal wrapping row layout: packs subviews left to right, centers each finished row and
/// wraps to a new line when the width runs out.
struct FlowLayout: Layout {
    var horizontalSpacing: CGFloat = 6
    var verticalSpacing: CGFloat = 6

    private struct Row {
        var items: [(index: Int, size: CGSize)] = []
        var width: CGFloat = 0
        var height: CGFloat = 0
    }

    private func rows(maxWidth: CGFloat, subviews: Subviews) -> [Row] {
        var result: [Row] = []
        var current = Row()
        for (index, subview) in subviews.enumerated() {
            let size = subview.sizeThatFits(.unspecified)
            let added = current.items.isEmpty ? size.width : size.width + horizontalSpacing
            if !current.items.isEmpty && current.width + added > maxWidth {
                result.append(current)
                current = Row()
            }
            current.width += current.items.isEmpty ? size.width : size.width + horizontalSpacing
            current.items.append((index, size))
            current.height = max(current.height, size.height)
        }
        if !current.items.isEmpty { result.append(current) }
        return result
    }

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxWidth = proposal.width ?? .greatestFiniteMagnitude
        let laidOutRows = rows(maxWidth: maxWidth, subviews: subviews)
        let height = laidOutRows.reduce(0) { $0 + $1.height } + CGFloat(max(0, laidOutRows.count - 1)) * verticalSpacing
        let width = laidOutRows.map(\.width).max() ?? 0
        return CGSize(width: proposal.width ?? width, height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let laidOutRows = rows(maxWidth: bounds.width, subviews: subviews)
        var y = bounds.minY
        for row in laidOutRows {
            var x = bounds.minX + max(0, (bounds.width - row.width) / 2)
            for item in row.items {
                subviews[item.index].place(
                    at: CGPoint(x: x, y: y + (row.height - item.size.height) / 2),
                    proposal: ProposedViewSize(item.size)
                )
                x += item.size.width + horizontalSpacing
            }
            y += row.height + verticalSpacing
        }
    }
}

struct GlassCardModifier: ViewModifier {
    @Environment(\.colorScheme) private var colorScheme
    var padding: CGFloat = 18

    func body(content: Content) -> some View {
        let palette = Palette.of(colorScheme)
        content
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 26, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .stroke(palette.stroke, lineWidth: 1)
            )
            .shadow(color: Color.black.opacity(colorScheme == .dark ? 0.30 : 0.08), radius: 16, x: 0, y: 8)
    }
}

extension View {
    func glassCard(padding: CGFloat = 18) -> some View {
        modifier(GlassCardModifier(padding: padding))
    }
}

struct GlassButtonStyle: ButtonStyle {
    var emphasized: Bool = false

    func makeBody(configuration: Configuration) -> some View {
        GlassButtonBody(configuration: configuration, emphasized: emphasized)
    }
}

private struct GlassButtonBody: View {
    let configuration: GlassButtonStyle.Configuration
    let emphasized: Bool
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let palette = Palette.of(colorScheme)
        configuration.label
            .font(.headline)
            .foregroundStyle(emphasized ? Color.white : palette.textPrimary)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 15)
            .padding(.horizontal, 12)
            .background(
                RoundedRectangle(cornerRadius: 22, style: .continuous)
                    .fill(emphasized ? palette.accent.opacity(0.9) : Color.white.opacity(colorScheme == .dark ? 0.10 : 0.62))
            )
            .overlay(
                RoundedRectangle(cornerRadius: 22, style: .continuous)
                    .stroke(palette.stroke, lineWidth: 1)
            )
            .shadow(color: Color.black.opacity(0.10), radius: 12, x: 0, y: 6)
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.easeOut(duration: 0.15), value: configuration.isPressed)
    }
}
