import SwiftUI
import shared

struct SchematicMapView: View {
    @EnvironmentObject private var store: MetroStore

    let highlight: [String]

    private static let canvasWidth: CGFloat = 1984.25
    private static let canvasHeight: CGFloat = 1417.32

    @State private var zoom: CGFloat = 1
    @State private var lastZoom: CGFloat = 1
    @State private var offset: CGSize = .zero
    @State private var lastOffset: CGSize = .zero
    @State private var tapped: TappedStation?

    private var highlighted: Set<String> { Set(highlight) }

    var body: some View {
        MetroScreen {
            GeometryReader { geo in
                let base = min(geo.size.width / Self.canvasWidth, geo.size.height / Self.canvasHeight)
                let contentWidth = Self.canvasWidth * base
                let contentHeight = Self.canvasHeight * base
                let originX = (geo.size.width - contentWidth) / 2
                let originY = (geo.size.height - contentHeight) / 2

                ZStack(alignment: .topLeading) {
                    Color.clear

                    Canvas { context, _ in
                        drawLines(context: &context, base: base)
                        drawHighlight(context: &context, base: base)
                        drawStations(context: &context, base: base)
                    }
                    .frame(width: contentWidth, height: contentHeight)
                    .scaleEffect(zoom, anchor: .center)
                    .offset(offset)
                    .position(x: geo.size.width / 2, y: geo.size.height / 2)
                    .contentShape(Rectangle())
                    .gesture(
                        DragGesture()
                            .onChanged { value in
                                offset = CGSize(
                                    width: lastOffset.width + value.translation.width,
                                    height: lastOffset.height + value.translation.height
                                )
                            }
                            .onEnded { _ in lastOffset = offset }
                    )
                    .simultaneousGesture(
                        MagnificationGesture()
                            .onChanged { value in
                                zoom = min(max(lastZoom * value, 1), 8)
                            }
                            .onEnded { _ in lastZoom = zoom }
                    )
                    .simultaneousGesture(
                        DragGesture(minimumDistance: 0)
                            .onEnded { value in
                                guard abs(value.translation.width) < 6,
                                      abs(value.translation.height) < 6 else { return }
                                let location = value.location
                                let localX = (location.x - geo.size.width / 2 - offset.width) / zoom + contentWidth / 2
                                let localY = (location.y - geo.size.height / 2 - offset.height) / zoom + contentHeight / 2
                                let tolerance = 24 / max(base * zoom, 0.0001)
                                if let station = nearestStation(svgX: localX / base, svgY: localY / base, tolerance: tolerance) {
                                    tapped = TappedStation(station: station)
                                }
                            }
                    )

                    VStack {
                        HStack {
                            Spacer()
                            VStack(spacing: 10) {
                                glassButton(icon: "plus.magnifyingglass") {
                                    zoom = min(zoom * 1.4, 8)
                                    lastZoom = zoom
                                }
                                glassButton(icon: "minus.magnifyingglass") {
                                    zoom = max(zoom / 1.4, 1)
                                    lastZoom = zoom
                                    if zoom == 1 {
                                        offset = .zero
                                        lastOffset = .zero
                                    }
                                }
                                glassButton(icon: "arrow.counterclockwise") {
                                    zoom = 1
                                    lastZoom = 1
                                    offset = .zero
                                    lastOffset = .zero
                                }
                            }
                        }
                        Spacer()
                    }
                    .padding(16)
                }
                .clipped()
            }
        }
        .navigationTitle("نقشه مترو")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(item: $tapped) { item in
            StationPreviewSheet(station: item.station, selection: nil)
                .metroDetentsMedium()
        }
    }

    private func glassButton(icon: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(.system(size: 16, weight: .semibold))
                .foregroundColor(.white)
                .frame(width: 42, height: 42)
                .glass(cornerRadius: 21, opacity: 0.3)
        }
    }

    // MARK: - Canvas drawing

    private func drawLines(context: inout GraphicsContext, base: CGFloat) {
        for line in store.schematics {
            guard line.points.count >= 2 else { continue }
            var path = Path()
            for (index, point) in line.points.enumerated() {
                let scaled = CGPoint(x: CGFloat(point.x) * base, y: CGFloat(point.y) * base)
                if index == 0 { path.move(to: scaled) } else { path.addLine(to: scaled) }
            }
            context.stroke(
                path,
                with: .color(MetroTheme.line(hex: line.colorHex).opacity(0.9)),
                style: StrokeStyle(lineWidth: 4, lineCap: .round, lineJoin: .round)
            )
        }
    }

    private func drawHighlight(context: inout GraphicsContext, base: CGFloat) {
        let points = highlight.compactMap { name in
            store.schematicStations.first { $0.name == name }
        }
        guard points.count >= 2 else { return }
        var path = Path()
        for (index, point) in points.enumerated() {
            let scaled = CGPoint(x: CGFloat(point.x) * base, y: CGFloat(point.y) * base)
            if index == 0 { path.move(to: scaled) } else { path.addLine(to: scaled) }
        }
        context.stroke(
            path,
            with: .color(Color(red: 0.0, green: 1.0, blue: 0.55)),
            style: StrokeStyle(lineWidth: 6, lineCap: .round, lineJoin: .round)
        )
        context.stroke(
            path,
            with: .color(Color(red: 0.0, green: 1.0, blue: 0.55).opacity(0.35)),
            style: StrokeStyle(lineWidth: 14, lineCap: .round, lineJoin: .round)
        )
    }

    private func drawStations(context: inout GraphicsContext, base: CGFloat) {
        for station in store.schematicStations {
            let point = CGPoint(x: CGFloat(station.x) * base, y: CGFloat(station.y) * base)
            let isHighlighted = highlighted.contains(station.name)
            let radius: CGFloat = isHighlighted ? 4.5 : 2.6
            let rect = CGRect(
                x: point.x - radius,
                y: point.y - radius,
                width: radius * 2,
                height: radius * 2
            )
            context.fill(
                Path(ellipseIn: rect),
                with: .color(isHighlighted ? Color(red: 0.0, green: 1.0, blue: 0.55) : .white)
            )
        }
    }

    private func nearestStation(svgX: CGFloat, svgY: CGFloat, tolerance: CGFloat) -> StationUi? {
        var best: (String, CGFloat)?
        for point in store.schematicStations {
            let dx = CGFloat(point.x) - svgX
            let dy = CGFloat(point.y) - svgY
            let distance = dx * dx + dy * dy
            if best == nil || distance < best!.1 {
                best = (point.name, distance)
            }
        }
        guard let best, best.1 <= tolerance * tolerance else { return nil }
        return store.station(best.0)
    }
}
