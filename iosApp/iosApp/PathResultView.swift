import SwiftUI
import shared

struct PathResultView: View {
    @EnvironmentObject private var store: MetroStore

    let from: StationUi
    let to: StationUi
    let dayOfWeek: Int32
    let departure: Double
    let transferDelay: Int32

    @State private var result: PathResultUi?
    @State private var loading = true

    var body: some View {
        MetroScreen {
            ScrollView {
                VStack(spacing: 14) {
                    summary
                    if loading {
                        ProgressView("در حال محاسبه مسیر…")
                            .padding(.top, 60)
                    } else if let result {
                        if let warning = result.warning, !warning.isEmpty {
                            Label(warning, systemImage: "exclamationmark.triangle.fill")
                                .font(.caption)
                                .foregroundColor(.orange)
                                .padding(12)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .glass(cornerRadius: 16, opacity: 0.1)
                        }
                        ForEach(Array(result.rows.enumerated()), id: \.offset) { _, row in
                            rowView(row)
                        }
                    } else {
                        Text("مسیری پیدا نشد")
                            .foregroundColor(MetroTheme.muted)
                            .padding(.top, 60)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 40)
            }
        }
        .navigationTitle("مسیر پیشنهادی")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                NavigationLink {
                    SchematicMapView(highlight: result?.stationNames ?? [])
                } label: {
                    Image(systemName: "map")
                }
                .disabled(result == nil)
            }
        }
        .onAppear(perform: load)
    }

    private var summary: some View {
        HStack(spacing: 14) {
            VStack(alignment: .trailing, spacing: 4) {
                Text(from.fa)
                    .font(.headline)
                    .foregroundColor(.white)
                Text("به سمت \(to.fa)")
                    .font(.caption)
                    .foregroundColor(MetroTheme.muted)
            }
            .frame(maxWidth: .infinity, alignment: .trailing)
            .environment(\.layoutDirection, .rightToLeft)

            Image(systemName: "arrow.left")
                .font(.title3.weight(.semibold))
                .foregroundColor(MetroTheme.accent)

            VStack(alignment: .leading, spacing: 2) {
                if let result {
                    Text(result.durationFa)
                        .font(.headline)
                        .foregroundColor(MetroTheme.accent)
                    Text("\(PersianText.digits("\(result.transferCount)")) تعویض · \(PersianText.digits("\(result.stationCount)")) ایستگاه")
                        .font(.caption2)
                        .foregroundColor(MetroTheme.muted)
                } else {
                    Text("—")
                        .font(.headline)
                        .foregroundColor(MetroTheme.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(16)
        .glass(cornerRadius: 22, opacity: 0.16)
    }

    @ViewBuilder
    private func rowView(_ row: PathRowUi) -> some View {
        if row.isTransfer {
            HStack(spacing: 10) {
                RoundedRectangle(cornerRadius: 3)
                    .fill(MetroTheme.line(hex: row.colorHex))
                    .frame(width: 5)
                VStack(alignment: .leading, spacing: 3) {
                    Text(row.titleFa)
                        .font(.subheadline.weight(.bold))
                        .foregroundColor(.white)
                        .environment(\.layoutDirection, .rightToLeft)
                    Text(row.titleEn)
                        .font(.system(size: 9, weight: .medium))
                        .foregroundColor(MetroTheme.muted)
                }
                Spacer()
                Image(systemName: "arrow.triangle.swap")
                    .font(.caption)
                    .foregroundColor(MetroTheme.muted)
            }
            .padding(12)
            .frame(maxWidth: .infinity)
            .glass(cornerRadius: 16, opacity: 0.18)
            .padding(.top, 4)
        } else if let station = store.station(row.stationNameEn) {
            NavigationLink {
                StationDetailView(
                    name: station.name,
                    line: Int(row.line),
                    branch: false
                )
            } label: {
                HStack(spacing: 12) {
                    Circle()
                        .fill(MetroTheme.line(hex: row.colorHex))
                        .frame(width: row.isPassthrough ? 7 : 10, height: row.isPassthrough ? 7 : 10)
                        .opacity(row.isPassthrough ? 0.45 : 1)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(row.stationNameFa)
                            .font(.subheadline.weight(.medium))
                            .foregroundColor(row.isPassthrough ? MetroTheme.muted : .white)
                            .environment(\.layoutDirection, .rightToLeft)
                        Text(row.stationNameEn)
                            .font(.system(size: 9))
                            .foregroundColor(MetroTheme.muted.opacity(0.75))
                    }
                    Spacer()
                    if !row.arrival.isEmpty {
                        Text(PersianText.digits(row.arrival))
                            .font(.system(size: 14, weight: .semibold, design: .rounded))
                            .foregroundColor(MetroTheme.muted)
                    }
                    Image(systemName: "chevron.forward")
                        .font(.system(size: 9, weight: .bold))
                        .foregroundColor(MetroTheme.muted.opacity(0.5))
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 11)
                .frame(maxWidth: .infinity)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(Color.white.opacity(row.isPassthrough ? 0.02 : 0.05))
                )
                .padding(.leading, 14)
            }
            .buttonStyle(.plain)
        }
    }

    private func load() {
        guard loading else { return }
        store.findPath(
            from: from.name,
            to: to.name,
            dayOfWeek: dayOfWeek,
            departure: departure,
            transferDelay: transferDelay
        ) { value in
            result = value
            loading = false
        }
    }
}
