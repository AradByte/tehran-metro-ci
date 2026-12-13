import SwiftUI
import shared

struct GuideView: View {
    @EnvironmentObject private var store: MetroStore

    @State private var expanded: Int?

    private var sections: [GuideUi] { store.guide() }

    var body: some View {
        MetroScreen {
            ScrollView {
                VStack(spacing: 12) {
                    ForEach(Array(sections.enumerated()), id: \.offset) { index, section in
                        GuideSectionCard(
                            section: section,
                            isExpanded: expanded == index
                        ) {
                            withAnimation(.easeInOut(duration: 0.22)) {
                                expanded = expanded == index ? nil : index
                            }
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 32)
            }
        }
        .navigationTitle("راهنمای مترو")
        .navigationBarTitleDisplayMode(.inline)
    }
}

private struct GuideSectionCard: View {
    let section: GuideUi
    let isExpanded: Bool
    let toggle: () -> Void

    private let icons = ["arrow.triangle.turn.up.right.diamond.fill", "ticket.fill", "shield.lefthalf.filled", "questionmark.bubble.fill"]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Button(action: toggle) {
                HStack(spacing: 12) {
                    Image(systemName: icon)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundColor(MetroTheme.accent)
                        .frame(width: 34, height: 34)
                        .background(MetroTheme.accent.opacity(0.16))
                        .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
                    Text(section.titleFa)
                        .font(.body.weight(.semibold))
                        .foregroundColor(.white)
                        .environment(\.layoutDirection, .rightToLeft)
                    Spacer()
                    Image(systemName: "chevron.down")
                        .font(.caption.weight(.bold))
                        .foregroundColor(MetroTheme.muted)
                        .rotationEffect(.degrees(isExpanded ? 180 : 0))
                }
                .padding(14)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)

            if isExpanded {
                Divider().overlay(MetroTheme.hairline)
                Text(section.bodyFa)
                    .font(.footnote)
                    .lineSpacing(5)
                    .foregroundColor(Color(white: 0.88))
                    .fixedSize(horizontal: false, vertical: true)
                    .environment(\.layoutDirection, .rightToLeft)
                    .padding(14)
            }
        }
        .glass(cornerRadius: 20, opacity: 0.14)
        .environment(\.layoutDirection, .leftToRight)
    }

    private var icon: String {
        let index = ["مسیریابی", "خرید بلیت", "نکات ایمنی", "سوالات متداول"].firstIndex(of: section.titleFa) ?? 0
        return icons[min(index, icons.count - 1)]
    }
}
