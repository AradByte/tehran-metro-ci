import SwiftUI
import shared

struct StationDetailView: View {
    @EnvironmentObject private var store: MetroStore

    let name: String
    let line: Int
    let branch: Bool

    private var detail: StationDetailUi? { store.detail(name) }
    private var station: StationUi? { detail?.station }

    var body: some View {
        MetroScreen {
            ScrollView {
                if let detail, let station {
                    VStack(spacing: 16) {
                        header(station)

                        NavigationLink {
                            TrainScheduleView(station: station, line: line, branch: branch)
                        } label: {
                            actionRow(
                                icon: "clock.badge.checkmark",
                                title: "زمان‌بندی قطارها",
                                subtitle: "ساعت حرکت به تفکیک مقصد"
                            )
                        }
                        .buttonStyle(.plain)

                        NavigationLink {
                            CityMapView(selection: nil, focus: name)
                        } label: {
                            actionRow(
                                icon: "mappin.and.ellipse",
                                title: "نمایش روی نقشه شهر",
                                subtitle: "موقعیت ایستگاه و ایستگاه‌های نزدیک"
                            )
                        }
                        .buttonStyle(.plain)

                        facilities(detail.facilities)

                        if !detail.buses.isEmpty {
                            buses(detail.buses)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)
                    .padding(.bottom, 40)
                } else {
                    ProgressView().padding(.top, 80)
                }
            }
        }
        .navigationTitle("ایستگاه")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func header(_ station: StationUi) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(station.fa)
                        .font(.title2.weight(.bold))
                        .foregroundColor(.white)
                        .environment(\.layoutDirection, .rightToLeft)
                    Text(station.name)
                        .font(.subheadline)
                        .foregroundColor(MetroTheme.muted)
                }
                Spacer()
                HStack(spacing: 6) {
                    ForEach(Array(station.lineNumbers.enumerated()), id: \.offset) { _, number in
                        LineBadge(number: number, size: 26)
                    }
                }
            }

            Divider().overlay(MetroTheme.hairline)

            HStack(alignment: .top, spacing: 8) {
                Image(systemName: "mappin.circle.fill")
                    .foregroundColor(MetroTheme.accent)
                Text(station.address ?? "آدرس ثبت نشده است")
                    .font(.footnote)
                    .foregroundColor(MetroTheme.muted)
                    .fixedSize(horizontal: false, vertical: true)
                    .environment(\.layoutDirection, .rightToLeft)
            }

            if station.disabled {
                Label("این ایستگاه موقتاً غیرفعال است", systemImage: "exclamationmark.triangle.fill")
                    .font(.caption)
                    .foregroundColor(.orange)
            }
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            ZStack {
                UIVisualEffectViewRepresentable(style: .systemUltraThinMaterialDark)
                LinearGradient(
                    colors: [MetroTheme.line(line).opacity(0.30), .clear],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
            }
            .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 26, style: .continuous)
                .strokeBorder(MetroTheme.line(line).opacity(0.35), lineWidth: 0.6)
        )
    }

    private func actionRow(icon: String, title: String, subtitle: String) -> some View {
        HStack(spacing: 14) {
            Image(systemName: icon)
                .font(.system(size: 19, weight: .semibold))
                .foregroundColor(MetroTheme.line(line))
                .frame(width: 40, height: 40)
                .background(MetroTheme.line(line).opacity(0.18))
                .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.body.weight(.semibold))
                    .foregroundColor(.white)
                    .environment(\.layoutDirection, .rightToLeft)
                Text(subtitle)
                    .font(.caption)
                    .foregroundColor(MetroTheme.muted)
                    .environment(\.layoutDirection, .rightToLeft)
            }
            Spacer()
            Image(systemName: "chevron.forward")
                .font(.footnote.weight(.bold))
                .foregroundColor(MetroTheme.muted)
        }
        .padding(14)
        .frame(maxWidth: .infinity)
        .glass(cornerRadius: 20, opacity: 0.14)
    }

    private func facilities(_ items: [FacilityUi]) -> some View {
        let available = items.filter { $0.available }
        let missing = items.filter { !$0.available }
        return VStack(alignment: .leading, spacing: 12) {
            Text("امکانات ایستگاه")
                .font(.headline)
                .foregroundColor(.white)
                .frame(maxWidth: .infinity, alignment: .trailing)
                .environment(\.layoutDirection, .rightToLeft)

            LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
                ForEach(Array(available.enumerated()), id: \.offset) { _, item in
                    FacilityTile(item: item)
                }
                ForEach(Array(missing.enumerated()), id: \.offset) { _, item in
                    FacilityTile(item: item)
                }
            }
        }
    }

    private func buses(_ items: [BusUi]) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("اتوبوس‌های نزدیک")
                .font(.headline)
                .foregroundColor(.white)
                .frame(maxWidth: .infinity, alignment: .trailing)
                .environment(\.layoutDirection, .rightToLeft)

            ForEach(Array(items.enumerated()), id: \.offset) { _, bus in
                VStack(alignment: .leading, spacing: 8) {
                    HStack {
                        Text(bus.distanceFa)
                            .font(.caption)
                            .foregroundColor(MetroTheme.accent)
                        Spacer()
                        Text(bus.name)
                            .font(.subheadline.weight(.semibold))
                            .foregroundColor(.white)
                            .environment(\.layoutDirection, .rightToLeft)
                    }
                    ForEach(Array(bus.lines.enumerated()), id: \.offset) { _, text in
                        Text(text)
                            .font(.caption)
                            .foregroundColor(MetroTheme.muted)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                            .environment(\.layoutDirection, .rightToLeft)
                    }
                }
                .padding(14)
                .frame(maxWidth: .infinity)
                .glass(cornerRadius: 18, opacity: 0.12)
            }
        }
    }
}

private struct FacilityTile: View {
    let item: FacilityUi

    var body: some View {
        HStack(spacing: 9) {
            Image(systemName: item.symbol)
                .font(.system(size: 15, weight: .semibold))
                .foregroundColor(item.available ? MetroTheme.accent : MetroTheme.muted.opacity(0.5))
                .frame(width: 26)
            VStack(alignment: .leading, spacing: 1) {
                Text(item.titleFa)
                    .font(.caption.weight(.semibold))
                    .foregroundColor(item.available ? .white : MetroTheme.muted.opacity(0.6))
                    .lineLimit(1)
                Text(item.titleEn)
                    .font(.system(size: 8, weight: .medium))
                    .foregroundColor(MetroTheme.muted.opacity(0.7))
                    .lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 9)
        .frame(maxWidth: .infinity, minHeight: 46)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(item.available ? Color.white.opacity(0.08) : Color.white.opacity(0.03))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .strokeBorder(Color.white.opacity(item.available ? 0.16 : 0.07), lineWidth: 0.5)
        )
    }
}
