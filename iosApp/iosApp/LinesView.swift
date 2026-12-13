import SwiftUI
import shared

struct LinesView: View {
    @EnvironmentObject private var store: MetroStore

    @State private var showMenu = false
    @State private var branchChoice: BranchChoice?
    @State private var pushLine: BranchChoice?

    var body: some View {
        MetroScreen {
            ScrollView {
                VStack(spacing: 14) {
                    ForEach(store.lines, id: \.number) { line in
                        LineCard(line: line) {
                            let number = Int(line.number)
                            if line.hasBranch {
                                branchChoice = BranchChoice(line: number, branch: false)
                            } else {
                                pushLine = BranchChoice(line: number, branch: false)
                            }
                        }
                    }
                    Text("نسخه \(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "—")")
                        .font(.caption2)
                        .foregroundColor(MetroTheme.muted)
                        .padding(.top, 8)
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 28)
            }
        }
        .navigationTitle("مترو تهران")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarLeading) {
                Button {
                    showMenu = true
                } label: {
                    Image(systemName: "line.3.horizontal")
                        .font(.system(size: 17, weight: .semibold))
                }
                .accessibilityLabel("منو")
            }
            ToolbarItem(placement: .navigationBarTrailing) {
                NavigationLink {
                    StationSearchView()
                } label: {
                    Image(systemName: "magnifyingglass")
                        .font(.system(size: 17, weight: .semibold))
                }
                .accessibilityLabel("جستجوی ایستگاه")
            }
        }
        .sheet(isPresented: $showMenu) {
            MenuSheet()
                .metroDetents()
        }
        .confirmationDialog(
            branchChoice.map { "خط \(PersianText.digits("\($0.line)"))" } ?? "",
            isPresented: Binding(
                get: { branchChoice != nil },
                set: { if !$0 { branchChoice = nil } }
            ),
            titleVisibility: .visible
        ) {
            if let choice = branchChoice, let line = store.line(choice.line) {
                Button("مسیر اصلی — \(line.mainEndFa)") {
                    pushLine = BranchChoice(line: choice.line, branch: false)
                    branchChoice = nil
                }
                if line.hasBranch {
                    Button("مسیر فرعی — \(line.branchEndFa ?? "")") {
                        pushLine = BranchChoice(line: choice.line, branch: true)
                        branchChoice = nil
                    }
                }
                Button("انصراف", role: .cancel) {
                    branchChoice = nil
                }
            }
        }
        .background(
            PushLink(
                isActive: Binding(
                    get: { pushLine != nil },
                    set: { if !$0 { pushLine = nil } }
                ),
                destination: Group {
                    if let choice = pushLine {
                        StationsView(line: choice.line, branch: choice.branch)
                    } else {
                        EmptyView()
                    }
                }
            )
        )
    }
}

private struct LineCard: View {
    let line: LineUi
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                ZStack {
                    Circle()
                        .fill(MetroTheme.line(Int(line.number)))
                        .frame(width: 46, height: 46)
                        .shadow(color: MetroTheme.line(Int(line.number)).opacity(0.55), radius: 12, y: 4)
                    Text(PersianText.digits("\(line.number)"))
                        .font(.system(size: 22, weight: .heavy, design: .rounded))
                        .foregroundColor(.white)
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text("خط \(PersianText.digits("\(line.number)"))")
                        .font(.headline)
                        .foregroundColor(.white)
                    Text(line.mainFaLabel)
                        .font(.caption)
                        .foregroundColor(MetroTheme.muted)
                        .lineLimit(1)
                    Text(line.mainEnLabel.uppercased())
                        .font(.system(size: 9, weight: .semibold))
                        .foregroundColor(MetroTheme.muted.opacity(0.8))
                        .lineLimit(1)
                }
                Spacer(minLength: 4)
                Image(systemName: "chevron.forward")
                    .font(.footnote.weight(.bold))
                    .foregroundColor(MetroTheme.muted)
            }
            .padding(16)
            .frame(maxWidth: .infinity)
            .background(
                ZStack {
                    UIVisualEffectViewRepresentable(style: .systemUltraThinMaterialDark)
                    MetroTheme.line(Int(line.number)).opacity(0.16)
                }
                .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
            )
            .overlay(
                RoundedRectangle(cornerRadius: 24, style: .continuous)
                    .strokeBorder(MetroTheme.line(Int(line.number)).opacity(0.35), lineWidth: 0.7)
            )
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Drawer

struct MenuSheet: View {
    @Environment(\.dismiss) private var dismiss
    @EnvironmentObject private var store: MetroStore

    private let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "—"

    var body: some View {
        NavigationView {
            List {
                NavigationLink {
                    StationSelectorView()
                } label: {
                    MenuRow(icon: "arrow.triangle.turn.up.right.diamond.fill", title: "مسیریابی", subtitle: "کوتاه‌ترین مسیر بین دو ایستگاه")
                }
                NavigationLink {
                    CityMapView(selection: nil)
                } label: {
                    MenuRow(icon: "map.fill", title: "نقشه شهر", subtitle: "ایستگاه‌ها روی نقشه تهران")
                }
                NavigationLink {
                    SchematicMapView(highlight: [])
                } label: {
                    MenuRow(icon: "point.topleft.down.curvedto.point.bottomright.up.fill", title: "نقشه مترو", subtitle: "نقشه شماتیک خطوط")
                }
                NavigationLink {
                    GuideView()
                } label: {
                    MenuRow(icon: "book.fill", title: "راهنمای مترو", subtitle: "مسیریابی، بلیت و نکات ایمنی")
                }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("مترو تهران")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("بستن") { dismiss() }
                }
            }
            .safeAreaInset(edge: .bottom) {
                Text("آخرین به‌روزرسانی — نسخه \(version)")
                    .font(.caption2)
                    .foregroundColor(MetroTheme.muted)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
            }
        }
        .navigationViewStyle(.stack)
    }
}

private struct MenuRow: View {
    let icon: String
    let title: String
    let subtitle: String

    var body: some View {
        HStack(spacing: 14) {
            Image(systemName: icon)
                .font(.system(size: 17, weight: .semibold))
                .foregroundColor(MetroTheme.accent)
                .frame(width: 34, height: 34)
                .background(MetroTheme.accent.opacity(0.16))
                .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                    .font(.body.weight(.semibold))
                Text(subtitle)
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
        }
        .padding(.vertical, 4)
    }
}
