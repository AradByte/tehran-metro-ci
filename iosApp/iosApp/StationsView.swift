import SwiftUI
import shared

struct StationsView: View {
    @EnvironmentObject private var store: MetroStore

    let line: Int
    let branch: Bool

    private var lineInfo: LineUi? { store.line(line) }
    private var stations: [StationUi] { store.orderedStations(line: Int32(line), branch: branch) }

    var body: some View {
        MetroScreen {
            ZStack {
                LinearGradient(
                    colors: [MetroTheme.line(line).opacity(0.35), MetroTheme.background],
                    startPoint: .top,
                    endPoint: .center
                )
                .ignoresSafeArea()

                ScrollView {
                    LazyVStack(spacing: 10) {
                        ForEach(Array(stations.enumerated()), id: \.offset) { index, station in
                            NavigationLink {
                                StationDetailView(name: station.name, line: line, branch: branch)
                            } label: {
                                StationRow(
                                    station: station,
                                    line: line,
                                    isFirst: index == 0,
                                    isLast: index == stations.count - 1
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)
                    .padding(.bottom, 32)
                }
            }
        }
        .navigationTitle(lineTitle)
        .navigationBarTitleDisplayMode(.inline)
    }

    private var lineTitle: String {
        guard let lineInfo else { return "خط \(PersianText.digits("\(line)"))" }
        let end = branch ? (lineInfo.branchEndFa ?? lineInfo.mainEndFa) : lineInfo.mainEndFa
        return "خط \(PersianText.digits("\(line)")) — \(end)"
    }
}

private struct StationRow: View {
    let station: StationUi
    let line: Int
    let isFirst: Bool
    let isLast: Bool

    var body: some View {
        HStack(spacing: 12) {
            VStack(spacing: 0) {
                Rectangle()
                    .fill(MetroTheme.line(line))
                    .frame(width: 3)
                    .opacity(isFirst ? 0 : 1)
                Circle()
                    .fill(.white)
                    .frame(width: 11, height: 11)
                    .overlay(
                        Circle().stroke(MetroTheme.line(line), lineWidth: 2.5)
                    )
                Rectangle()
                    .fill(MetroTheme.line(line))
                    .frame(width: 3)
                    .opacity(isLast ? 0 : 1)
            }
            .frame(width: 12, height: 52)

            VStack(alignment: .leading, spacing: 3) {
                Text(station.fa)
                    .font(.body.weight(.semibold))
                    .foregroundColor(.white)
                    .environment(\.layoutDirection, .rightToLeft)
                Text(station.name.uppercased())
                    .font(.system(size: 10, weight: .medium))
                    .foregroundColor(MetroTheme.muted)
            }
            Spacer(minLength: 4)

            if station.disabled {
                Text("غیرفعال")
                    .font(.caption2)
                    .foregroundColor(.orange)
            }

            let transfers = station.lineNumbers.filter { $0 != line }
            ForEach(Array(transfers.enumerated()), id: \.offset) { _, number in
                LineBadge(number: number, size: 22)
            }

            Image(systemName: "chevron.forward")
                .font(.caption2.weight(.bold))
                .foregroundColor(MetroTheme.muted.opacity(0.7))
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .frame(maxWidth: .infinity)
        .glass(cornerRadius: 18, opacity: 0.16)
    }
}
