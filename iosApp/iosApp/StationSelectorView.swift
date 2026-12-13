import SwiftUI
import shared

struct PathRequest: Identifiable {
    let id = UUID()
    let from: StationUi
    let to: StationUi
    let dayOfWeek: Int32
    let departure: Double
    let transferDelay: Int32
}

private enum PickSide: Identifiable {
    case from, to
    var id: Int { self == .from ? 0 : 1 }
}

struct StationSelectorView: View {
    @EnvironmentObject private var store: MetroStore

    @State private var from: StationUi?
    @State private var to: StationUi?
    @State private var editing: PickSide?
    @State private var transferDelay = 8
    @State private var dayOfWeek = DayClock.isoWeekday
    @State private var departure = Date()
    @State private var request: PathRequest?

    private let days: [(Int32, String)] = [
        (6, "شنبه"), (7, "یکشنبه"), (1, "دوشنبه"), (2, "سه‌شنبه"),
        (3, "چهارشنبه"), (4, "پنجشنبه"), (5, "جمعه")
    ]

    private var valid: Bool {
        guard let from, let to else { return false }
        return from.name != to.name
    }

    var body: some View {
        MetroScreen {
            ScrollView {
                VStack(spacing: 16) {
                    stationCard
                    optionsCard
                    Button(action: submit) {
                        HStack {
                            Image(systemName: "arrow.triangle.turn.up.right.diamond.fill")
                            Text("یافتن مسیر")
                                .font(.headline)
                        }
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 15)
                        .background(valid ? MetroTheme.accent : Color.white.opacity(0.12))
                        .clipShape(RoundedRectangle(cornerRadius: 18, style: .continuous))
                    }
                    .disabled(!valid)

                    if !valid {
                        Text("مبدأ و مقصد را انتخاب کنید")
                            .font(.caption)
                            .foregroundColor(MetroTheme.muted)
                    }

                    NavigationLink {
                        CityMapView(selection: nil)
                    } label: {
                        Label("دیدن ایستگاه‌ها روی نقشه شهر", systemImage: "map")
                            .font(.subheadline)
                            .foregroundColor(MetroTheme.accent)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 32)
            }
        }
        .navigationTitle("مسیریابی")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $editing) { side in
            StationPickerView(
                title: side == .from ? "انتخاب مبدأ" : "انتخاب مقصد"
            ) { station in
                if side == .from { from = station } else { to = station }
                editing = nil
            }
        }
        .background(
            PushLink(
                isActive: Binding(
                    get: { request != nil },
                    set: { if !$0 { request = nil } }
                ),
                destination: Group {
                    if let request {
                        PathResultView(
                            from: request.from,
                            to: request.to,
                            dayOfWeek: request.dayOfWeek,
                            departure: request.departure,
                            transferDelay: request.transferDelay
                        )
                    } else {
                        EmptyView()
                    }
                }
            )
        )
    }

    private var stationCard: some View {
        VStack(spacing: 0) {
            stationRow(side: .from, station: from, label: "مبدأ", icon: "circle.circle.fill")
            Divider().overlay(MetroTheme.hairline).padding(.leading, 52)
            stationRow(side: .to, station: to, label: "مقصد", icon: "mappin.circle.fill")
            Divider().overlay(MetroTheme.hairline).padding(.leading, 52)
            Button {
                let oldFrom = from
                from = to
                to = oldFrom
            } label: {
                Label("جابه‌جایی مبدأ و مقصد", systemImage: "arrow.up.arrow.down")
                    .font(.footnote.weight(.semibold))
                    .foregroundColor(MetroTheme.accent)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
            }
        }
        .glass(cornerRadius: 22, opacity: 0.16)
    }

    private func stationRow(side: PickSide, station: StationUi?, label: String, icon: String) -> some View {
        Button {
            editing = side
        } label: {
            HStack(spacing: 12) {
                Image(systemName: icon)
                    .font(.system(size: 18))
                    .foregroundColor(side == .from ? .green : MetroTheme.accent)
                    .frame(width: 30)
                VStack(alignment: .leading, spacing: 2) {
                    Text(label)
                        .font(.caption2)
                        .foregroundColor(MetroTheme.muted)
                    Text(station.map { "\($0.fa) · \($0.name)" } ?? "انتخاب ایستگاه")
                        .font(.body.weight(.medium))
                        .foregroundColor(station == nil ? MetroTheme.muted : .white)
                        .lineLimit(1)
                }
                Spacer()
                Image(systemName: "chevron.forward")
                    .font(.caption.weight(.bold))
                    .foregroundColor(MetroTheme.muted)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 14)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private var optionsCard: some View {
        VStack(spacing: 0) {
            HStack {
                Text("زمان سوار شدن")
                    .font(.subheadline)
                Spacer()
                DatePicker(
                    "",
                    selection: $departure,
                    displayedComponents: .hourAndMinute
                )
                .labelsHidden()
                .environment(\.layoutDirection, .leftToRight)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            Divider().overlay(MetroTheme.hairline).padding(.leading, 14)

            HStack {
                Text("روز")
                    .font(.subheadline)
                Spacer()
                Picker("روز", selection: $dayOfWeek) {
                    ForEach(days, id: \.0) { day in
                        Text(day.1).tag(day.0)
                    }
                }
                .pickerStyle(.menu)
                .environment(\.layoutDirection, .rightToLeft)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 6)

            Divider().overlay(MetroTheme.hairline).padding(.leading, 14)

            Stepper(value: $transferDelay, in: 0...30) {
                HStack {
                    Text("زمان تعویض خط")
                        .font(.subheadline)
                    Spacer()
                    Text("\(PersianText.digits("\(transferDelay)")) دقیقه")
                        .font(.subheadline.weight(.semibold))
                        .foregroundColor(MetroTheme.accent)
                }
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
        }
        .glass(cornerRadius: 22, opacity: 0.14)
    }

    private func submit() {
        guard let from, let to, valid else { return }
        let calendar = Calendar.current
        let seconds = calendar.component(.hour, from: departure) * 3600
            + calendar.component(.minute, from: departure) * 60
        request = PathRequest(
            from: from,
            to: to,
            dayOfWeek: dayOfWeek,
            departure: Double(seconds) / 86_400.0,
            transferDelay: Int32(transferDelay)
        )
    }
}

// MARK: - Station picker sheet

struct StationPickerView: View {
    @EnvironmentObject private var store: MetroStore
    @Environment(\.dismiss) private var dismiss

    let title: String
    let onSelect: (StationUi) -> Void

    @State private var query = ""

    private var results: [StationUi] {
        query.trimmingCharacters(in: .whitespaces).isEmpty
            ? store.allStations
            : store.search(query)
    }

    var body: some View {
        NavigationView {
            List(results, id: \.name) { station in
                Button {
                    onSelect(station)
                } label: {
                    HStack(spacing: 12) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(station.fa)
                                .font(.body.weight(.medium))
                                .foregroundColor(.primary)
                            Text(station.name)
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                        Spacer()
                        ForEach(Array(station.lineNumbers.prefix(4).enumerated()), id: \.offset) { _, number in
                            LineBadge(number: number, size: 20)
                        }
                    }
                }
            }
            .listStyle(.plain)
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "جستجوی ایستگاه")
            .disableAutocorrection(true)
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("بستن") { dismiss() }
                }
            }
        }
        .navigationViewStyle(.stack)
    }
}
