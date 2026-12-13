import SwiftUI
import MapKit
import CoreLocation
import shared

final class StationAnnotation: MKPointAnnotation {
    let station: StationUi
    init(station: StationUi) {
        self.station = station
        super.init()
        coordinate = CLLocationCoordinate2D(latitude: station.latitude, longitude: station.longitude)
        title = station.fa
        subtitle = station.name
    }
}

final class MetroLineOverlay: MKPolyline {
    var color: UIColor = .systemBlue
}

struct TappedStation: Identifiable {
    let id = UUID()
    let station: StationUi
}

// MARK: - SwiftUI wrapper

struct CityMapView: View {
    @EnvironmentObject private var store: MetroStore

    let selection: ((StationUi) -> Void)?
    var focus: String?

    @State private var tapped: TappedStation?
    @State private var locateSignal = 0
    @State private var focusSignal = 0

    init(selection: ((StationUi) -> Void)? = nil, focus: String? = nil) {
        self.selection = selection
        self.focus = focus
    }

    var body: some View {
        MetroScreen {
            ZStack(alignment: .bottomTrailing) {
                MetroMapRepresentable(
                    lines: store.cityLines,
                    stations: store.allStations.filter { $0.hasCoordinates },
                    focusName: focus,
                    focusSignal: focusSignal,
                    locateSignal: locateSignal,
                    onTap: { station in
                        tapped = TappedStation(station: station)
                    }
                )
                .ignoresSafeArea(edges: .bottom)

                VStack(spacing: 12) {
                    glassButton(icon: "location.fill", label: "موقعیت من") {
                        locateSignal += 1
                    }
                    if focus != nil {
                        glassButton(icon: "scope", label: "تمرکز") {
                            focusSignal += 1
                        }
                    }
                }
                .padding(18)
            }
        }
        .navigationTitle("نقشه شهر")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $tapped) { item in
            StationPreviewSheet(station: item.station, selection: selection)
                .metroDetents()
        }
    }

    private func glassButton(icon: String, label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 18, weight: .semibold))
                .foregroundColor(.white)
                .frame(width: 48, height: 48)
                .glass(cornerRadius: 24, opacity: 0.28)
        }
        .accessibilityLabel(label)
    }
}

// MARK: - UIViewRepresentable

private struct MetroMapRepresentable: UIViewRepresentable {
    let lines: [CityLineUi]
    let stations: [StationUi]
    let focusName: String?
    let focusSignal: Int
    let locateSignal: Int
    let onTap: (StationUi) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(onTap: onTap)
    }

    func makeUIView(context: Context) -> MKMapView {
        let map = MKMapView(frame: .zero)
        map.overrideUserInterfaceStyle = .dark
        map.mapType = .mutedStandard
        map.pointOfInterestFilter = .excludingAll
        map.showsCompass = false
        map.showsScale = false
        map.showsUserLocation = true
        map.delegate = context.coordinator
        map.register(MKMarkerAnnotationView.self, forAnnotationViewWithReuseIdentifier: "station")

        let tehran = CLLocationCoordinate2D(latitude: 35.6892, longitude: 51.3890)
        map.setRegion(MKCoordinateRegion(center: tehran, span: MKCoordinateSpan(latitudeDelta: 0.34, longitudeDelta: 0.34)), animated: false)

        for line in lines {
            let coordinates = line.points.map {
                CLLocationCoordinate2D(latitude: $0.latitude, longitude: $0.longitude)
            }
            guard coordinates.count >= 2 else { continue }
            let overlay = MetroLineOverlay(coordinates: coordinates, count: coordinates.count)
            overlay.color = UIColor(MetroTheme.line(hex: line.colorHex))
            map.addOverlay(overlay)
        }

        for station in stations {
            map.addAnnotation(StationAnnotation(station: station))
        }

        if let focusName, let station = stations.first(where: { $0.name == focusName }) {
            let region = MKCoordinateRegion(
                center: CLLocationCoordinate2D(latitude: station.latitude, longitude: station.longitude),
                span: MKCoordinateSpan(latitudeDelta: 0.02, longitudeDelta: 0.02)
            )
            map.setRegion(region, animated: false)
        }

        context.coordinator.lastLocate = locateSignal
        context.coordinator.lastFocus = focusSignal
        context.coordinator.map = map
        return map
    }

    func updateUIView(_ map: MKMapView, context: Context) {
        context.coordinator.onTap = onTap
        context.coordinator.map = map

        if locateSignal != context.coordinator.lastLocate {
            context.coordinator.lastLocate = locateSignal
            let manager = CLLocationManager()
            if manager.authorizationStatus == .notDetermined {
                manager.requestWhenInUseAuthorization()
            }
            map.setUserTrackingMode(.follow, animated: true)
        }

        if focusSignal != context.coordinator.lastFocus {
            context.coordinator.lastFocus = focusSignal
            if let focusName, let station = stations.first(where: { $0.name == focusName }) {
                map.setRegion(
                    MKCoordinateRegion(
                        center: CLLocationCoordinate2D(latitude: station.latitude, longitude: station.longitude),
                        span: MKCoordinateSpan(latitudeDelta: 0.02, longitudeDelta: 0.02)
                    ),
                    animated: true
                )
            }
        }
    }

    final class Coordinator: NSObject, MKMapViewDelegate {
        var onTap: (StationUi) -> Void
        weak var map: MKMapView?
        var lastLocate = 0
        var lastFocus = 0

        init(onTap: @escaping (StationUi) -> Void) {
            self.onTap = onTap
        }

        func mapView(_ mapView: MKMapView, rendererFor overlay: MKOverlay) -> MKOverlayRenderer {
            guard let line = overlay as? MetroLineOverlay else {
                return MKOverlayRenderer(overlay: overlay)
            }
            let renderer = MKPolylineRenderer(polyline: line)
            renderer.strokeColor = line.color
            renderer.lineWidth = 4.5
            renderer.lineCap = .round
            renderer.lineJoin = .round
            return renderer
        }

        func mapView(_ mapView: MKMapView, viewFor annotation: MKAnnotation) -> MKAnnotationView? {
            guard let station = annotation as? StationAnnotation else { return nil }
            let view = mapView.dequeueReusableAnnotationView(withIdentifier: "station", for: station) as? MKMarkerAnnotationView
            view?.annotation = station
            view?.canShowCallout = false
            view?.markerTintColor = UIColor(MetroTheme.line(station.station.lineNumbers.first ?? 1))
            view?.glyphImage = UIImage(systemName: "tram.fill")
            view?.displayPriority = .required
            return view
        }

        func mapView(_ mapView: MKMapView, didSelect view: MKAnnotationView) {
            guard let station = (view.annotation as? StationAnnotation)?.station else { return }
            mapView.deselectAnnotation(view.annotation, animated: false)
            onTap(station)
        }
    }
}

// MARK: - Station preview

struct StationPreviewSheet: View {
    @EnvironmentObject private var store: MetroStore
    @Environment(\.dismiss) private var dismiss

    let station: StationUi
    let selection: ((StationUi) -> Void)?

    private var detail: StationDetailUi? { store.detail(station.name) }

    var body: some View {
        NavigationView {
            List {
                Section {
                    VStack(alignment: .leading, spacing: 6) {
                        Text(station.fa)
                            .font(.title3.weight(.bold))
                            .environment(\.layoutDirection, .rightToLeft)
                        Text(station.name)
                            .font(.subheadline)
                            .foregroundColor(.secondary)
                        HStack(spacing: 6) {
                            ForEach(Array(station.lineNumbers.enumerated()), id: \.offset) { _, number in
                                LinePill(number: number)
                            }
                        }
                    }
                    .padding(.vertical, 4)
                }

                if let address = station.address, !address.isEmpty {
                    Section("آدرس") {
                        Text(address)
                            .environment(\.layoutDirection, .rightToLeft)
                    }
                }

                if let detail, !detail.facilities.filter({ $0.available }).isEmpty {
                    Section("امکانات") {
                        let available = detail.facilities.filter { $0.available }
                        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 8) {
                            ForEach(Array(available.prefix(8).enumerated()), id: \.offset) { _, item in
                                Label(item.titleFa, systemImage: item.symbol)
                                    .font(.caption)
                                    .lineLimit(1)
                            }
                        }
                    }
                }

                Section {
                    NavigationLink {
                        TrainScheduleView(station: station, line: station.lineNumbers.first ?? 1, branch: false)
                    } label: {
                        Label("زمان‌بندی قطارها", systemImage: "clock")
                    }
                    NavigationLink {
                        StationDetailView(
                            name: station.name,
                            line: station.lineNumbers.first ?? 1,
                            branch: false
                        )
                    } label: {
                        Label("اطلاعات کامل ایستگاه", systemImage: "info.circle")
                    }
                }

                if let selection {
                    Section {
                        Button {
                            selection(station)
                            dismiss()
                        } label: {
                            Label("انتخاب این ایستگاه", systemImage: "checkmark.circle.fill")
                                .font(.body.weight(.semibold))
                        }
                    }
                }
            }
            .listStyle(.insetGrouped)
            .navigationTitle("ایستگاه")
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
