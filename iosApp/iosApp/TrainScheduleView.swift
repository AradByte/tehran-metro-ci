import SwiftUI
import shared

struct TrainScheduleView: View {
    @EnvironmentObject private var store: MetroStore

    let station: StationUi
    let line: Int
    let branch: Bool

    @State private var destinations: [ScheduleDestinationUi] = []
    @State private var destinationIndex = 0
    @State private var typeIndex = 0
    @State private var loaded = false
    @State private var now = DayClock.fraction

    private let clock = Timer.publish(every: 1, on: .main, in: .common).autoconnect()

    private var destination: ScheduleDestinationUi? {
        guard destinations.indices.contains(destinationIndex) else { return nil }
        return destinations[destinationIndex]
    }

    private var day: ScheduleDayUi? {
        guard let destination, destination.days.indices.contains(typeIndex) else { return nil }
        return destination.days[typeIndex]
    }

    var body: some View {
        MetroScreen {
            ScrollView {
                VStack(spacing: 16) {
                    header
                    if loaded && destinations.isEmpty {
                        emptyState
                    } else if !destinations.isEmpty {
                        destinationPicker
                        if let destination, destination.days.count > 1 {
                            typePicker(destination)
                        }
                        if let day {
                            timetable(day)
                        }
                    } else {
                        ProgressView().padding(.top, 60)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)
                .padding(.bottom, 32)
            }
        }
        .navigationTitle("زمان‌بندی")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear(perform: load)
        .onReceive(clock) { _ in now = DayClock.fraction }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("زمان‌بندی ایستگاه")
                .font(.caption)
                .foregroundColor(MetroTheme.muted)
                .environment(\.layoutDirection, .rightToLeft)
            Text(station.fa)
                .font(.title2.weight(.bold))
                .foregroundColor(.white)
                .environment(\.layoutDirection, .rightToLeft)
            HStack(spacing: 6) {
                LinePill(number: line)
                Text(station.name)
                    .font(.caption)
                    .foregroundColor(MetroTheme.muted)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            ZStack {
                UIVisualEffectViewRepresentable(style: .systemUltraThinMaterialDark)
                MetroTheme.line(line).opacity(0.22)
            }
            .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 24, style: .continuous)
                .strokeBorder(MetroTheme.line(line).opacity(0.35), lineWidth: 0.6)
        )
    }

    private var destinationPicker: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("مقصد")
                .font(.caption)
                .foregroundColor(MetroTheme.muted)
                .environment(\.layoutDirection, .rightToLeft)
                .frame(maxWidth: .infinity, alignment: .trailing)
            Picker("مقصد", selection: $destinationIndex) {
                ForEach(Array(destinations.enumerated()), id: \.offset) { index, item in
                    Text(item.destinationFa).tag(index)
                }
            }
            .pickerStyle(.segmented)
            .environment(\.layoutDirection, .rightToLeft)
            .onChange(of: destinationIndex) { _ in typeIndex = 0 }
        }
    }

    private func typePicker(_ destination: ScheduleDestinationUi) -> some View {
        Picker("روز", selection: $typeIndex) {
            ForEach(Array(destination.days.enumerated()), id: \.offset) { index, day in
                Text(day.titleFa).tag(index)
            }
        }
        .pickerStyle(.segmented)
        .environment(\.layoutDirection, .rightToLeft)
    }

    private func timetable(_ day: ScheduleDayUi) -> some View {
        let minutes = day.times.compactMap { text -> (String, Int)? in
            let parts = text.split(separator: ":")
            guard parts.count == 2, let hours = Int(parts[0]), let mins = Int(parts[1]) else { return nil }
            return (text, hours * 60 + mins)
        }
        let nowMinutes = Int(now * 1440)
        let nextIndex = minutes.firstIndex { $0.1 >= nowMinutes }

        return VStack(spacing: 0) {
            HStack {
                Text(day.isToday ? "امروز" : day.titleFa)
                    .font(.footnote.weight(.semibold))
                    .foregroundColor(.white)
                Spacer()
                Text("\(PersianText.digits("\(day.times.count)")) حرکت")
                    .font(.caption2)
                    .foregroundColor(MetroTheme.muted)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)

            Divider().overlay(MetroTheme.hairline)

            LazyVStack(spacing: 0) {
                ForEach(Array(minutes.enumerated()), id: \.offset) { index, item in
                    let isPast = day.isToday && item.1 < nowMinutes
                    let isNext = index == nextIndex
                    HStack(spacing: 12) {
                        Text(PersianText.digits(item.0))
                            .font(.system(size: 17, weight: .semibold, design: .rounded))
                            .foregroundColor(isNext ? MetroTheme.line(line) : (isPast ? MetroTheme.muted.opacity(0.4) : .white))
                            .frame(width: 74, alignment: .leading)
                        if isNext {
                            Text("قطار بعدی")
                                .font(.caption2.weight(.bold))
                                .padding(.horizontal, 8)
                                .padding(.vertical, 3)
                                .background(MetroTheme.line(line).opacity(0.2))
                                .foregroundColor(MetroTheme.line(line))
                                .clipShape(Capsule())
                        }
                        Spacer()
                        if day.isToday && !isPast {
                            Text(remainingText(item.1 - nowMinutes))
                                .font(.caption)
                                .foregroundColor(isNext ? .white : MetroTheme.muted)
                        }
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 9)
                    .background(isNext ? MetroTheme.line(line).opacity(0.12) : Color.clear)
                    Divider().overlay(MetroTheme.hairline.opacity(0.5))
                }
            }
        }
        .glass(cornerRadius: 22, opacity: 0.14)
    }

    private var emptyState: some View {
        VStack(spacing: 10) {
            Image(systemName: "clock.badge.xmark")
                .font(.system(size: 34))
                .foregroundColor(MetroTheme.muted)
            Text("زمان‌بندی برای این ایستگاه موجود نیست")
                .font(.subheadline)
                .foregroundColor(MetroTheme.muted)
            if station.disabled {
                Text("این ایستگاه غیرفعال است")
                    .font(.caption)
                    .foregroundColor(.orange)
            }
        }
        .padding(.top, 60)
    }

    private func remainingText(_ minutes: Int) -> String {
        if minutes <= 0 { return "اکنون" }
        if minutes < 60 { return "\(PersianText.digits("\(minutes)")) دقیقه" }
        let hours = minutes / 60
        let rest = minutes % 60
        return "\(PersianText.digits("\(hours)")) ساعت و \(PersianText.digits("\(rest)")) دقیقه"
    }

    private func load() {
        guard !loaded else { return }
        store.schedules(station: station.name, line: Int32(line), branch: branch) { result in
            destinations = result
            destinationIndex = 0
            typeIndex = 0
            loaded = true
        }
    }
}
