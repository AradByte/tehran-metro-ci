import Foundation
import shared

/// One place where the SwiftUI layer touches the Kotlin bridge.
/// Everything is cached after the first read; schedules and path results are async.
final class MetroStore: ObservableObject {
    private let bridge = MetroBridge()

    let lines: [LineUi]
    let allStations: [StationUi]
    let schematics: [SchematicLineUi]
    let schematicStations: [SchematicStationUi]
    let cityLines: [CityLineUi]

    private var orderedCache: [String: [StationUi]] = [:]
    private var detailCache: [String: StationDetailUi] = [:]

    init() {
        lines = bridge.lines()
        allStations = bridge.allStations()
        schematics = bridge.schematicLines()
        schematicStations = bridge.schematicStations()
        cityLines = bridge.cityLines()
    }

    func line(_ number: Int) -> LineUi? {
        lines.first { Int($0.number) == number }
    }

    func orderedStations(line: Int32, branch: Bool) -> [StationUi] {
        let key = "\(line)-\(branch)"
        if let cached = orderedCache[key] { return cached }
        let value = bridge.orderedStations(line: line, branch: branch)
        orderedCache[key] = value
        return value
    }

    func station(_ name: String) -> StationUi? {
        allStations.first { $0.name == name }
    }

    func detail(_ name: String) -> StationDetailUi? {
        if let cached = detailCache[name] { return cached }
        guard let value = bridge.stationDetail(name: name) else { return nil }
        detailCache[name] = value
        return value
    }

    func search(_ query: String) -> [StationUi] {
        bridge.searchStations(query: query)
    }

    func nearby(latitude: Double, longitude: Double, limit: Int32 = 3) -> [StationDistanceUi] {
        bridge.nearbyStations(latitude: latitude, longitude: longitude, limit: limit)
    }

    func guide() -> [GuideUi] {
        bridge.guide()
    }

    func schedules(
        station: String,
        line: Int32,
        branch: Bool,
        completion: @escaping ([ScheduleDestinationUi]) -> Void
    ) {
        bridge.schedules(stationName: station, line: line, branch: branch, completion: completion)
    }

    func findPath(
        from: String,
        to: String,
        dayOfWeek: Int32,
        departure: Double,
        transferDelay: Int32,
        completion: @escaping (PathResultUi?) -> Void
    ) {
        bridge.findPath(
            fromEn: from,
            toEn: to,
            dayOfWeek: dayOfWeek,
            departureFraction: departure,
            transferDelay: transferDelay,
            completion: completion
        )
    }
}

// MARK: - Small Swift-side helpers on top of bridge models

extension StationUi {
    var lineNumbers: [Int] {
        lineCsv.split(separator: ",").compactMap { Int($0.trimmingCharacters(in: .whitespaces)) }
    }

    var colorHexes: [String] {
        colorCsv.split(separator: ",").map { String($0) }
    }

    var hasCoordinates: Bool {
        latitude != 0 || longitude != 0
    }
}

extension LineUi {
    var mainFaLabel: String { "\(mainStartFa) ← \(mainEndFa)" }
    var mainEnLabel: String { "\(mainStartEn) – \(mainEndEn)" }
}

/// Fraction of the current local day, matching the shared `TimeUtils` contract.
enum DayClock {
    static var fraction: Double {
        let now = Date()
        let calendar = Calendar.current
        let seconds = calendar.component(.hour, from: now) * 3600
            + calendar.component(.minute, from: now) * 60
            + calendar.component(.second, from: now)
        return Double(seconds) / 86_400.0
    }

    /// ISO weekday, Monday = 1 … Sunday = 7.
    static var isoWeekday: Int32 {
        let value = Calendar.current.component(.weekday, from: Date()) // Sunday = 1
        return Int32(value == 1 ? 7 : value - 1)
    }
}
