import SwiftUI
import shared

struct StationSearchView: View {
    @EnvironmentObject private var store: MetroStore

    @State private var query = ""

    private var results: [StationUi] {
        let trimmed = query.trimmingCharacters(in: .whitespaces)
        return trimmed.isEmpty ? [] : store.search(trimmed)
    }

    var body: some View {
        MetroScreen {
            List {
                if query.trimmingCharacters(in: .whitespaces).isEmpty {
                    VStack(spacing: 10) {
                        Image(systemName: "magnifyingglass")
                            .font(.system(size: 32))
                            .foregroundColor(MetroTheme.muted)
                        Text("نام ایستگاه را جستجو کنید")
                            .font(.subheadline)
                            .foregroundColor(MetroTheme.muted)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.top, 80)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                } else if results.isEmpty {
                    VStack(spacing: 10) {
                        Image(systemName: "face.dashed")
                            .font(.system(size: 32))
                            .foregroundColor(MetroTheme.muted)
                        Text("نتیجه‌ای برای «\(query)» پیدا نشد")
                            .font(.subheadline)
                            .foregroundColor(MetroTheme.muted)
                            .environment(\.layoutDirection, .rightToLeft)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.top, 80)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                } else {
                    ForEach(results, id: \.name) { station in
                        NavigationLink {
                            StationDetailView(
                                name: station.name,
                                line: station.lineNumbers.first ?? 1,
                                branch: false
                            )
                        } label: {
                            HStack(spacing: 12) {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(station.fa)
                                        .font(.body.weight(.medium))
                                        .environment(\.layoutDirection, .rightToLeft)
                                    Text(station.name)
                                        .font(.caption)
                                        .foregroundColor(.secondary)
                                }
                                Spacer()
                                ForEach(Array(station.lineNumbers.prefix(4).enumerated()), id: \.offset) { _, number in
                                    LineBadge(number: number, size: 20)
                                }
                            }
                            .padding(.vertical, 2)
                        }
                    }
                }
            }
            .listStyle(.plain)
            .scrollContentBackgroundHiddenCompat()
            .searchable(
                text: $query,
                placement: .navigationBarDrawer(displayMode: .always),
                prompt: "جستجوی ایستگاه…"
            )
            .disableAutocorrection(true)
        }
        .navigationTitle("جستجو")
        .navigationBarTitleDisplayMode(.inline)
    }
}

extension View {
    /// Hides the grouped list background on iOS 16+, keeps iOS 15 behaviour otherwise.
    @ViewBuilder
    func scrollContentBackgroundHiddenCompat() -> some View {
        if #available(iOS 16.0, *) {
            scrollContentBackground(.hidden)
        } else {
            self
        }
    }
}
