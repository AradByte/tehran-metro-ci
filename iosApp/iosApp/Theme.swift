import SwiftUI
import UIKit

// MARK: - Palette

enum MetroTheme {
    static let background = Color(red: 0.14, green: 0.14, blue: 0.14)      // #242424
    static let surface = Color(red: 0.18, green: 0.18, blue: 0.18)
    static let accent = Color(red: 0.07, green: 0.47, blue: 0.80)         // #1278CC
    static let text = Color.white
    static let muted = Color(white: 0.72)
    static let hairline = Color.white.opacity(0.16)

    static func line(_ number: Int) -> Color {
        switch number {
        case 1: return Color(red: 0.827, green: 0.267, blue: 0.247)
        case 2: return Color(red: 0.176, green: 0.412, blue: 0.659)
        case 3: return Color(red: 0.306, green: 0.671, blue: 0.804)
        case 4: return Color(red: 0.941, green: 0.651, blue: 0.204)
        case 5: return Color(red: 0.286, green: 0.592, blue: 0.486)
        case 6: return Color(red: 0.910, green: 0.384, blue: 0.624)
        case 7: return Color(red: 0.600, green: 0.298, blue: 0.631)
        default: return Color(white: 0.53)
        }
    }

    static func line(hex: String) -> Color {
        guard let value = UInt32(hex, radix: 16) else { return Color(white: 0.53) }
        return Color(
            red: Double((value >> 16) & 0xFF) / 255.0,
            green: Double((value >> 8) & 0xFF) / 255.0,
            blue: Double(value & 0xFF) / 255.0
        )
    }
}

// MARK: - Graphics helpers

extension Color {
    init(hex: String) {
        guard let value = UInt32(hex, radix: 16) else {
            self = Color(white: 0.53)
            return
        }
        self.init(
            red: Double((value >> 16) & 0xFF) / 255.0,
            green: Double((value >> 8) & 0xFF) / 255.0,
            blue: Double(value & 0xFF) / 255.0
        )
    }
}

/// Native iOS material used for every "liquid glass" chrome element.
struct GlassBackground: ViewModifier {
    var cornerRadius: CGFloat = 22
    var blur: UIBlurEffect.Style = .systemUltraThinMaterialDark
    var strokeOpacity: Double = 0.22

    func body(content: Content) -> some View {
        content
            .background(
                UIVisualEffectViewRepresentable(style: blur)
                    .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            )
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(Color.white.opacity(strokeOpacity), lineWidth: 0.5)
            )
    }
}

struct UIVisualEffectViewRepresentable: UIViewRepresentable {
    let style: UIBlurEffect.Style

    func makeUIView(context: Context) -> UIVisualEffectView {
        let view = UIVisualEffectView(effect: UIBlurEffect(style: style))
        view.backgroundColor = .clear
        return view
    }

    func updateUIView(_ uiView: UIVisualEffectView, context: Context) {
        uiView.effect = UIBlurEffect(style: style)
    }
}

extension View {
    func glass(cornerRadius: CGFloat = 22, opacity: Double = 0.22) -> some View {
        modifier(GlassBackground(cornerRadius: cornerRadius, strokeOpacity: opacity))
    }

    /// Sheet detents are iOS 16+; the deployment target is iOS 15, so guard them.
    @ViewBuilder
    func metroDetents() -> some View {
        if #available(iOS 16.0, *) {
            presentationDetents([.medium, .large])
                .presentationDragIndicator(.visible)
        } else {
            self
        }
    }

    @ViewBuilder
    func metroDetentsMedium() -> some View {
        if #available(iOS 16.0, *) {
            presentationDetents([.medium])
                .presentationDragIndicator(.visible)
        } else {
            self
        }
    }
}

// MARK: - Text helpers

enum PersianText {
    private static let digits: [(Character, Character)] = [
        ("0", "۰"), ("1", "۱"), ("2", "۲"), ("3", "۳"), ("4", "۴"),
        ("5", "۵"), ("6", "۶"), ("7", "۷"), ("8", "۸"), ("9", "۹")
    ]

    static func digits(_ value: String) -> String {
        var output = ""
        output.reserveCapacity(value.count)
        for character in value {
            if let match = digits.first(where: { $0.0 == character }) {
                output.append(match.1)
            } else {
                output.append(character)
            }
        }
        return output
    }

    static func clock(_ fraction: Double) -> String {
        let totalSeconds = Int((fraction * 86_400.0).rounded()) % 86_400
        let hours = totalSeconds / 3600
        let minutes = (totalSeconds % 3600) / 60
        return String(format: "%02d:%02d", hours, minutes)
    }

    static func clockFa(_ fraction: Double) -> String {
        digits(clock(fraction))
    }
}

// MARK: - Shared row pieces

struct LineBadge: View {
    let number: Int
    var size: CGFloat = 26

    var body: some View {
        Text(PersianText.digits("\(number)"))
            .font(.system(size: size * 0.56, weight: .bold))
            .foregroundColor(.white)
            .frame(width: size, height: size)
            .background(MetroTheme.line(number))
            .clipShape(Circle())
    }
}

struct LinePill: View {
    let number: Int

    var body: some View {
        Text(PersianText.digits("خط \(number)"))
            .font(.caption.bold())
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(MetroTheme.line(number).opacity(0.22))
            .foregroundColor(MetroTheme.line(number))
            .clipShape(Capsule())
    }
}

struct SectionCard<Content: View>: View {
    let title: String?
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            if let title {
                Text(title)
                    .font(.footnote.weight(.semibold))
                    .foregroundColor(MetroTheme.muted)
            }
            content
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .glass(cornerRadius: 20, opacity: 0.14)
    }
}
