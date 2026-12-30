import SwiftUI

private let revealPerCharMs: Double = 150
private let minRevealMs: Double = 3200
private let maxRevealMs: Double = 5600
private let sealSeconds: Double = 0.42
private let holdSeconds: Double = 2.4
private let exitSeconds: Double = 0.9
private let exitSkipSeconds: Double = 0.24
private let charOverlap: CGFloat = 2.4

private let splashPaperTop = Color(red: 248.0 / 255.0, green: 240.0 / 255.0, blue: 224.0 / 255.0)
private let splashPaperMid = Color(red: 241.0 / 255.0, green: 228.0 / 255.0, blue: 200.0 / 255.0)
private let splashPaperBottom = Color(red: 230.0 / 255.0, green: 211.0 / 255.0, blue: 174.0 / 255.0)
private let splashInk = Color(red: 46.0 / 255.0, green: 39.0 / 255.0, blue: 33.0 / 255.0)
private let splashInkSoft = Color(red: 74.0 / 255.0, green: 63.0 / 255.0, blue: 53.0 / 255.0)
private let splashInkFaint = Color(red: 110.0 / 255.0, green: 95.0 / 255.0, blue: 80.0 / 255.0)
private let splashFiberInk = Color(red: 122.0 / 255.0, green: 102.0 / 255.0, blue: 72.0 / 255.0)
private let splashMoonGlow = Color(red: 255.0 / 255.0, green: 239.0 / 255.0, blue: 196.0 / 255.0)
private let splashMoonFace = Color(red: 255.0 / 255.0, green: 247.0 / 255.0, blue: 227.0 / 255.0)
private let splashStar = Color(red: 168.0 / 255.0, green: 137.0 / 255.0, blue: 79.0 / 255.0)
private let splashFarInk = Color(red: 94.0 / 255.0, green: 104.0 / 255.0, blue: 112.0 / 255.0)
private let splashMidInk = Color(red: 76.0 / 255.0, green: 86.0 / 255.0, blue: 94.0 / 255.0)
private let splashNearInk = Color(red: 59.0 / 255.0, green: 66.0 / 255.0, blue: 72.0 / 255.0)
private let splashVignette = Color(red: 138.0 / 255.0, green: 110.0 / 255.0, blue: 72.0 / 255.0)
private let splashHintInk = Color(red: 111.0 / 255.0, green: 96.0 / 255.0, blue: 80.0 / 255.0)

/// Launch animation: the whole poem reveals character by character on a parchment scroll
/// (right-to-left vertical columns), then the 「好眠」 seal stamps down, the finished poem holds
/// for a moment and the scroll fades out. A tap anywhere skips straight to the end.
struct PoemSplashView: View {
    let poem: Poem?
    let onFinished: () -> Void
    var onExitStarted: () -> Void = {}

    @State private var reveal: CGFloat = 0
    @State private var seal: CGFloat = 0
    @State private var exit: CGFloat = 0
    @State private var skipped = false
    @State private var finished = false

    private var skipHintOpacity: Double {
        let fadeIn = min(max((Double(reveal) - 0.10) / 0.12, 0), 1)
        return fadeIn * 0.6
    }

    var body: some View {
        ZStack {
            SplashPaperBackground(reveal: reveal)
                .ignoresSafeArea()
            if let poem {
                SplashPoemLayout(poem: poem, reveal: reveal, seal: seal, exit: exit)
                    .padding(.horizontal, 22)
                    .padding(.vertical, 28)
            }
            VStack {
                Spacer()
                Text("轻触任意处跳过")
                    .font(.system(size: 12, weight: .regular, design: .serif))
                    .tracking(2)
                    .foregroundStyle(splashHintInk)
                    .opacity(skipHintOpacity)
                    .padding(.bottom, 26)
            }
        }
        .opacity(1 - Double(exit))
        .contentShape(Rectangle())
        .onTapGesture { skipped = true }
        .task(id: skipped) { await run() }
    }

    @MainActor
    private func run() async {
        guard !finished else { return }
        guard let poem else {
            finished = true
            onFinished()
            return
        }
        if skipped {
            var transaction = Transaction()
            transaction.disablesAnimations = true
            withTransaction(transaction) {
                reveal = 1
                seal = 1
            }
            onExitStarted()
            withAnimation(.easeOut(duration: exitSkipSeconds)) { exit = 1 }
            try? await Task.sleep(for: .seconds(exitSkipSeconds))
            if !Task.isCancelled {
                finished = true
                onFinished()
            }
            return
        }
        let revealMs = min(max(Double(poem.charCount) * revealPerCharMs, minRevealMs), maxRevealMs)
        withAnimation(.linear(duration: revealMs / 1000)) { reveal = 1 }
        try? await Task.sleep(for: .seconds(revealMs / 1000))
        guard !Task.isCancelled else { return }
        withAnimation(.easeInOut(duration: sealSeconds)) { seal = 1 }
        try? await Task.sleep(for: .seconds(sealSeconds))
        guard !Task.isCancelled else { return }
        try? await Task.sleep(for: .seconds(holdSeconds))
        guard !Task.isCancelled else { return }
        onExitStarted()
        withAnimation(.easeInOut(duration: exitSeconds)) { exit = 1 }
        try? await Task.sleep(for: .seconds(exitSeconds))
        guard !Task.isCancelled else { return }
        finished = true
        onFinished()
    }
}

private struct SplashPoemLayout: View {
    let poem: Poem
    let reveal: CGFloat
    let seal: CGFloat
    let exit: CGFloat

    @ScaledMetric(relativeTo: .title) private var baseMain: CGFloat = 27
    @ScaledMetric(relativeTo: .body) private var baseSmall: CGFloat = 15

    private let baseColGap: CGFloat = 12
    private let baseGroupGap: CGFloat = 22
    private let baseTinyGap: CGFloat = 8
    private let baseSealGap: CGFloat = 12

    var body: some View {
        GeometryReader { geo in
            let mainCols = poem.lines.count
            let maxChars = poem.lines.map(\.count).max() ?? 0
            let naturalW = CGFloat(mainCols) * baseMain * 1.08
                + CGFloat(max(0, mainCols - 1)) * baseColGap
                + baseGroupGap
                + baseSmall * 1.08
            let naturalH = CGFloat(maxChars) * baseMain * 1.30
            let availW = geo.size.width * 0.96
            let availH = geo.size.height * 0.80
            let scale = min(1, min(availW / max(naturalW, 1), availH / max(naturalH, 1)))
            let prefix = linePrefixes

            HStack(alignment: .top, spacing: 0) {
                signatureColumn(
                    smallFont: baseSmall * scale,
                    tinyGap: baseTinyGap * scale,
                    sealGap: baseSealGap * scale,
                    scale: scale
                )
                Color.clear.frame(width: baseGroupGap * scale)
                ForEach(Array(stride(from: mainCols - 1, through: 0, by: -1)), id: \.self) { lineIdx in
                    poemColumn(
                        line: poem.lines[lineIdx],
                        baseIndex: prefix[lineIdx],
                        fontSize: baseMain * scale
                    )
                    if lineIdx > 0 {
                        Color.clear.frame(width: baseColGap * scale)
                    }
                }
            }
            .offset(y: -12 * exit)
            .frame(width: geo.size.width, height: geo.size.height, alignment: .center)
        }
    }

    private var linePrefixes: [Int] {
        var result: [Int] = []
        var running = 0
        for line in poem.lines {
            result.append(running)
            running += line.count
        }
        return result
    }

    private func poemColumn(line: String, baseIndex: Int, fontSize: CGFloat) -> some View {
        VStack(spacing: 0) {
            ForEach(Array(line.enumerated()), id: \.offset) { index, ch in
                let e = easeOutCubic(charProgress(reveal, index: baseIndex + index, total: poem.charCount))
                Text(String(ch))
                    .font(.system(size: fontSize, weight: .medium, design: .serif))
                    .foregroundStyle(splashInk)
                    .frame(width: fontSize * 1.08, height: fontSize * 1.30)
                    .opacity(Double(e))
                    .scaleEffect(0.80 + 0.20 * e)
                    .offset(y: (1 - e) * 5)
            }
        }
    }

    private func signatureColumn(smallFont: CGFloat, tinyGap: CGFloat, sealGap: CGFloat, scale: CGFloat) -> some View {
        let signatureAlpha = min(max(seal, 0), 1)
        return VStack(spacing: 0) {
            VStack(spacing: 0) {
                ForEach(Array(poem.title.enumerated()), id: \.offset) { _, ch in
                    Text(String(ch))
                        .font(.system(size: smallFont, weight: .medium, design: .serif))
                        .foregroundStyle(splashInkSoft)
                        .frame(width: smallFont * 1.08, height: smallFont * 1.16)
                }
                Color.clear.frame(height: tinyGap)
                ForEach(Array(poem.authorLine.enumerated()), id: \.offset) { _, ch in
                    Text(String(ch))
                        .font(.system(size: smallFont, design: .serif))
                        .foregroundStyle(splashInkFaint)
                        .frame(width: smallFont * 1.08, height: smallFont * 1.16)
                }
            }
            .opacity(Double(signatureAlpha))
            Color.clear.frame(height: sealGap)
            sealStamp(width: 30 * scale, height: 44 * scale, fontSize: smallFont * 0.92)
        }
    }

    private func sealStamp(width: CGFloat, height: CGFloat, fontSize: CGFloat) -> some View {
        let corner = width * 0.16
        let e = easeOutCubic(min(max(seal, 0), 1))
        return RoundedRectangle(cornerRadius: corner, style: .continuous)
            .fill(PoemSealStyle.red)
            .overlay(
                RoundedRectangle(cornerRadius: corner, style: .continuous)
                    .strokeBorder(PoemSealStyle.cream.opacity(0.82), lineWidth: width * 0.045)
            )
            .frame(width: width, height: height)
            .overlay(
                Text("好\n眠")
                    .font(.system(size: fontSize, weight: .bold, design: .serif))
                    .multilineTextAlignment(.center)
                    .lineSpacing(fontSize * 0.2)
                    .foregroundStyle(PoemSealStyle.cream)
            )
            .opacity(Double(e))
            .scaleEffect(1.55 - 0.55 * e)
            .rotationEffect(.degrees(Double(-9 * (1 - e))))
    }
}

private func charProgress(_ p: CGFloat, index: Int, total: Int) -> CGFloat {
    guard total > 0 else { return 1 }
    let raw = (p * (CGFloat(total) + charOverlap) - CGFloat(index)) / charOverlap
    return min(max(raw, 0), 1)
}

private func easeOutCubic(_ t: CGFloat) -> CGFloat {
    let inv = 1 - t
    return 1 - inv * inv * inv
}

private struct SplashPaperBackground: View {
    let reveal: CGFloat

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height
            let decor = Double(min(max(reveal * 2.4, 0), 1))
            let rect = CGRect(origin: .zero, size: size)

            context.fill(Path(rect), with: .linearGradient(
                Gradient(stops: [
                    .init(color: splashPaperTop, location: 0),
                    .init(color: splashPaperMid, location: 0.52),
                    .init(color: splashPaperBottom, location: 1),
                ]),
                startPoint: .zero,
                endPoint: CGPoint(x: 0, y: h)
            ))

            for fiber in SplashTexture.fibers {
                var path = Path()
                path.move(to: CGPoint(x: fiber.x0 * w, y: fiber.y0 * h))
                path.addLine(to: CGPoint(x: fiber.x1 * w, y: fiber.y1 * h))
                context.stroke(
                    path,
                    with: .color(splashFiberInk.opacity(fiber.alpha * decor)),
                    style: StrokeStyle(lineWidth: fiber.width, lineCap: .round)
                )
            }

            for star in SplashTexture.stars {
                let r = star.radius
                let starRect = CGRect(x: star.x * w - r, y: star.y * h - r, width: r * 2, height: r * 2)
                context.fill(Path(ellipseIn: starRect), with: .color(splashStar.opacity(star.alpha * decor)))
            }

            let moonCenter = CGPoint(x: w * 0.21, y: h * 0.145)
            let moonRadius = w * 0.082
            let glowRadius = moonRadius * 3.6
            let glowRect = CGRect(
                x: moonCenter.x - glowRadius,
                y: moonCenter.y - glowRadius,
                width: glowRadius * 2,
                height: glowRadius * 2
            )
            context.fill(Path(ellipseIn: glowRect), with: .radialGradient(
                Gradient(colors: [
                    splashMoonGlow.opacity(0.42 * decor),
                    splashMoonGlow.opacity(0.15 * decor),
                    splashMoonGlow.opacity(0),
                ]),
                center: moonCenter,
                startRadius: 0,
                endRadius: glowRadius
            ))
            let faceRect = CGRect(
                x: moonCenter.x - moonRadius,
                y: moonCenter.y - moonRadius,
                width: moonRadius * 2,
                height: moonRadius * 2
            )
            context.fill(Path(ellipseIn: faceRect), with: .color(splashMoonFace.opacity(0.92 * decor)))

            var far = Path()
            far.move(to: CGPoint(x: 0, y: 0.80 * h))
            far.addCurve(
                to: CGPoint(x: 0.32 * w, y: 0.72 * h),
                control1: CGPoint(x: 0.12 * w, y: 0.74 * h),
                control2: CGPoint(x: 0.20 * w, y: 0.77 * h)
            )
            far.addCurve(
                to: CGPoint(x: 0.62 * w, y: 0.77 * h),
                control1: CGPoint(x: 0.42 * w, y: 0.68 * h),
                control2: CGPoint(x: 0.50 * w, y: 0.75 * h)
            )
            far.addCurve(
                to: CGPoint(x: 0.94 * w, y: 0.74 * h),
                control1: CGPoint(x: 0.74 * w, y: 0.79 * h),
                control2: CGPoint(x: 0.84 * w, y: 0.72 * h)
            )
            far.addCurve(
                to: CGPoint(x: w, y: 0.75 * h),
                control1: CGPoint(x: 0.97 * w, y: 0.745 * h),
                control2: CGPoint(x: 0.99 * w, y: 0.75 * h)
            )
            far.addLine(to: CGPoint(x: w, y: h))
            far.addLine(to: CGPoint(x: 0, y: h))
            far.closeSubpath()
            context.fill(far, with: .color(splashFarInk.opacity(0.085 * decor)))

            var mid = Path()
            mid.move(to: CGPoint(x: 0, y: 0.86 * h))
            mid.addCurve(
                to: CGPoint(x: 0.40 * w, y: 0.83 * h),
                control1: CGPoint(x: 0.14 * w, y: 0.80 * h),
                control2: CGPoint(x: 0.26 * w, y: 0.86 * h)
            )
            mid.addCurve(
                to: CGPoint(x: 0.78 * w, y: 0.85 * h),
                control1: CGPoint(x: 0.54 * w, y: 0.80 * h),
                control2: CGPoint(x: 0.64 * w, y: 0.88 * h)
            )
            mid.addCurve(
                to: CGPoint(x: w, y: 0.85 * h),
                control1: CGPoint(x: 0.88 * w, y: 0.83 * h),
                control2: CGPoint(x: 0.95 * w, y: 0.86 * h)
            )
            mid.addLine(to: CGPoint(x: w, y: h))
            mid.addLine(to: CGPoint(x: 0, y: h))
            mid.closeSubpath()
            context.fill(mid, with: .color(splashMidInk.opacity(0.14 * decor)))

            var near = Path()
            near.move(to: CGPoint(x: 0, y: 0.93 * h))
            near.addCurve(
                to: CGPoint(x: 0.48 * w, y: 0.92 * h),
                control1: CGPoint(x: 0.18 * w, y: 0.89 * h),
                control2: CGPoint(x: 0.30 * w, y: 0.95 * h)
            )
            near.addCurve(
                to: CGPoint(x: w, y: 0.91 * h),
                control1: CGPoint(x: 0.66 * w, y: 0.89 * h),
                control2: CGPoint(x: 0.80 * w, y: 0.95 * h)
            )
            near.addLine(to: CGPoint(x: w, y: h))
            near.addLine(to: CGPoint(x: 0, y: h))
            near.closeSubpath()
            context.fill(near, with: .color(splashNearInk.opacity(0.20 * decor)))

            let fadeTop = h * 0.84
            context.fill(
                Path(CGRect(x: 0, y: fadeTop, width: w, height: h - fadeTop)),
                with: .linearGradient(
                    Gradient(colors: [
                        splashPaperBottom.opacity(0),
                        splashPaperBottom.opacity(0.85 * decor),
                    ]),
                    startPoint: CGPoint(x: 0, y: fadeTop),
                    endPoint: CGPoint(x: 0, y: h)
                )
            )

            let vignetteCenter = CGPoint(x: w * 0.5, y: h * 0.46)
            context.fill(Path(rect), with: .radialGradient(
                Gradient(colors: [
                    splashVignette.opacity(0),
                    splashVignette.opacity(0.10 * decor),
                ]),
                center: vignetteCenter,
                startRadius: 0,
                endRadius: max(w, h) * 0.72
            ))
        }
        .background(splashPaperMid)
    }
}

private enum SplashTexture {
    struct Fiber {
        let x0: Double
        let y0: Double
        let x1: Double
        let y1: Double
        let alpha: Double
        let width: Double
    }

    struct Star {
        let x: Double
        let y: Double
        let radius: Double
        let alpha: Double
    }

    static let fibers: [Fiber] = {
        var rng = SeededGenerator(seed: 20261229)
        return (0..<120).map { _ in
            let x = Double.random(in: 0..<1, using: &rng)
            let y = Double.random(in: 0..<1, using: &rng)
            let len = 0.03 + Double.random(in: 0..<1, using: &rng) * 0.10
            let angle = (Double.random(in: 0..<1, using: &rng) - 0.5) * 1.1
            let x1 = min(max(x + len * cos(angle), 0), 1)
            let y1 = min(max(y + len * sin(angle) * 0.4, 0), 1)
            let alpha = 0.018 + Double.random(in: 0..<1, using: &rng) * 0.032
            let width = 0.6 + Double.random(in: 0..<1, using: &rng) * 1.0
            return Fiber(x0: x, y0: y, x1: x1, y1: y1, alpha: alpha, width: width)
        }
    }()

    static let stars: [Star] = {
        var rng = SeededGenerator(seed: 424242)
        return (0..<14).map { _ in
            let x = 0.34 + Double.random(in: 0..<1, using: &rng) * 0.58
            let y = 0.05 + Double.random(in: 0..<1, using: &rng) * 0.32
            let radius = 0.6 + Double.random(in: 0..<1, using: &rng) * 1.1
            let alpha = 0.14 + Double.random(in: 0..<1, using: &rng) * 0.22
            return Star(x: x, y: y, radius: radius, alpha: alpha)
        }
    }()
}
