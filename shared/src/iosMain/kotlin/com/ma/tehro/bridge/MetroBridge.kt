package com.ma.tehro.bridge

import com.ma.tehro.common.COLOR_LINE_1
import com.ma.tehro.common.COLOR_LINE_2
import com.ma.tehro.common.COLOR_LINE_3
import com.ma.tehro.common.COLOR_LINE_4
import com.ma.tehro.common.COLOR_LINE_5
import com.ma.tehro.common.COLOR_LINE_6
import com.ma.tehro.common.COLOR_LINE_7
import com.ma.tehro.common.LineEndpoints
import com.ma.tehro.common.STATION_COORDS_QUALIFIER
import com.ma.tehro.common.TimeUtils
import com.ma.tehro.common.calculateDistance
import com.ma.tehro.common.fractionToTime
import com.ma.tehro.common.toFarsiNumber
import com.ma.tehro.domain.common.BilingualName
import com.ma.tehro.domain.line.Station
import com.ma.tehro.domain.line.repository.LineRepository
import com.ma.tehro.domain.map.MapStationCoordinate
import com.ma.tehro.domain.path.PathStep
import com.ma.tehro.domain.path.PathTimeCalculator
import com.ma.tehro.domain.path.repository.PathRepository
import com.ma.tehro.domain.schedule.ScheduleType
import com.ma.tehro.domain.schedule.StationSchedule
import com.ma.tehro.domain.schedule.repository.ScheduleRepository
import com.ma.tehro.feature.guide.components.guideSections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.qualifier.named
import org.koin.mp.KoinPlatform

/**
 * Plain, Swift-friendly facade over the shared repositories.
 *
 * The native iOS app never talks to Koin, coroutines or Compose directly: every value
 * crosses the bridge as a flat class with primitive/String/List properties, and every
 * suspend operation reports back through a completion closure on the main queue.
 */
class MetroBridge {

    private val koin = KoinPlatform.getKoin()
    private val lineRepository: LineRepository = koin.get()
    private val pathRepository: PathRepository = koin.get()
    private val scheduleRepository: ScheduleRepository = koin.get()
    private val stationCoords: Map<String, MapStationCoordinate> =
        koin.get(named(STATION_COORDS_QUALIFIER))
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // ---------------------------------------------------------------- lines & stations

    fun lines(): List<LineUi> = lineRepository.getLines.mapNotNull { lineUi(it) }

    fun line(line: Int): LineUi? = lineUi(line)

    fun orderedStations(line: Int, branch: Boolean): List<StationUi> =
        lineRepository.getOrderedStationsByLine(line, branch).map { stationUi(it) }

    fun allStations(): List<StationUi> =
        pathRepository.getStations().values
            .map { stationUi(it) }
            .sortedBy { it.fa }

    fun searchStations(query: String): List<StationUi> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        return pathRepository.getStations().values
            .filter {
                it.name.contains(needle, ignoreCase = true) ||
                    it.translations.fa.contains(needle, ignoreCase = true)
            }
            .map { stationUi(it) }
            .sortedBy { it.fa }
    }

    fun station(name: String): StationUi? =
        pathRepository.getStations()[name]?.let { stationUi(it) }

    fun stationDetail(name: String): StationDetailUi? {
        val station = pathRepository.getStations()[name] ?: return null
        return StationDetailUi(
            station = stationUi(station),
            facilities = facilitiesOf(station),
            buses = busesOf(station)
        )
    }

    fun nearbyStations(latitude: Double, longitude: Double, limit: Int): List<StationDistanceUi> =
        pathRepository.getStations().values
            .map { it to calculateDistance(latitude, longitude, it.latitude, it.longitude) }
            .sortedBy { it.second }
            .take(limit)
            .map { (station, distance) ->
                StationDistanceUi(
                    station = stationUi(station),
                    distanceFa = distanceFa(distance),
                    distanceEn = distanceEn(distance)
                )
            }

    // ---------------------------------------------------------------- maps

    fun cityLines(): List<CityLineUi> {
        val result = mutableListOf<CityLineUi>()
        for (line in lineRepository.getLines) {
            val variants = if (LineEndpoints.hasBranch(line)) listOf(false, true) else listOf(false)
            for (branch in variants) {
                val points = lineRepository.getOrderedStationsByLine(line, branch).mapNotNull { station ->
                    val latitude = runCatching { station.latitude }.getOrNull() ?: return@mapNotNull null
                    val longitude = runCatching { station.longitude }.getOrNull() ?: return@mapNotNull null
                    GeoPointUi(latitude = latitude, longitude = longitude)
                }
                if (points.size >= 2) {
                    result.add(CityLineUi(line = line, colorHex = lineColorHex(line), branch = branch, points = points))
                }
            }
        }
        return result
    }

    fun cityStations(): List<StationUi> =
        pathRepository.getStations().values
            .filter { runCatching { it.latitude }.isSuccess && runCatching { it.longitude }.isSuccess }
            .map { stationUi(it) }

    fun schematicLines(): List<SchematicLineUi> {
        val result = mutableListOf<SchematicLineUi>()
        for (line in lineRepository.getLines) {
            val variants = if (LineEndpoints.hasBranch(line)) listOf(false, true) else listOf(false)
            for (branch in variants) {
                val points = lineRepository.getOrderedStationsByLine(line, branch).mapNotNull { station ->
                    val coord = stationCoords[station.name] ?: return@mapNotNull null
                    SchematicPointUi(x = coord.x.toDouble(), y = coord.y.toDouble())
                }
                if (points.size >= 2) {
                    result.add(SchematicLineUi(line = line, colorHex = lineColorHex(line), branch = branch, points = points))
                }
            }
        }
        return result
    }

    fun schematicStations(): List<SchematicStationUi> =
        stationCoords.mapNotNull { (name, coord) ->
            val station = pathRepository.getStations()[name] ?: return@mapNotNull null
            SchematicStationUi(
                name = name,
                fa = station.translations.fa,
                x = coord.x.toDouble(),
                y = coord.y.toDouble(),
                lineCsv = station.lines.joinToString(",")
            )
        }

    // ---------------------------------------------------------------- schedules

    fun schedules(stationName: String, line: Int, branch: Boolean, completion: (List<ScheduleDestinationUi>) -> Unit) {
        scope.launch {
            val raw = runCatching { scheduleRepository.getByStation(stationName, line, branch) }
                .getOrDefault(emptyList())
            val result = buildSchedules(raw)
            withContext(Dispatchers.Main) { completion(result) }
        }
    }

    private fun buildSchedules(raw: List<StationSchedule>): List<ScheduleDestinationUi> {
        if (raw.isEmpty()) return emptyList()
        val todayType = TimeUtils.getScheduleTypeForCurrentDay(raw.flatMap { it.timetable.keys })
        val now = TimeUtils.getCurrentTimeAsDouble()
        return raw.map { schedule ->
            val days = schedule.timetable.map { (type, times) ->
                val sorted = times.sorted()
                val isToday = type == todayType
                ScheduleDayUi(
                    typeId = type.id,
                    titleFa = scheduleTitle(type),
                    isToday = isToday,
                    times = sorted.map { formatClock(it) },
                    nextTime = if (isToday) sorted.firstOrNull { it >= now }?.let { formatClock(it) } else null
                )
            }.sortedBy { it.typeId }
            ScheduleDestinationUi(
                destinationFa = schedule.destination.fa,
                destinationEn = schedule.destination.en,
                days = days
            )
        }
    }

    // ---------------------------------------------------------------- path finding

    fun findPath(
        fromEn: String,
        toEn: String,
        dayOfWeek: Int,
        departureFraction: Double,
        transferDelay: Int,
        completion: (PathResultUi?) -> Unit
    ) {
        scope.launch {
            val result = runCatching {
                val steps = pathRepository.findShortestPath(fromEn, toEn)
                if (steps.isEmpty()) return@runCatching null
                val times = koin.get<PathTimeCalculator>().calculate(
                    path = steps,
                    transferDelay = transferDelay,
                    dayOfWeek = dayOfWeek,
                    currentTime = departureFraction
                )

                var cursor = 0
                val rows = steps.map { step ->
                    when (step) {
                        is PathStep.Transfer -> PathRowUi(
                            isTransfer = true,
                            line = step.line,
                            colorHex = lineColorHex(step.line),
                            titleFa = "خط ${step.line.toFarsiNumber()} به سمت ${step.destination.fa}",
                            titleEn = "LINE ${step.line} TO ${step.destination.en.uppercase()}",
                            stationNameEn = "",
                            stationNameFa = step.station,
                            isPassthrough = false,
                            arrival = ""
                        )

                        is PathStep.Station -> {
                            val match = times.stationTimes.getOrNull(cursor)
                            val arrival = if (match != null && match.stationName == step.station.name) {
                                cursor += 1
                                formatClock(match.time)
                            } else {
                                ""
                            }
                            PathRowUi(
                                isTransfer = false,
                                line = step.line,
                                colorHex = lineColorHex(step.line),
                                titleFa = "",
                                titleEn = "",
                                stationNameEn = step.station.name,
                                stationNameFa = step.station.translations.fa,
                                isPassthrough = step.isPassthrough,
                                arrival = arrival
                            )
                        }
                    }
                }

                PathResultUi(
                    rows = rows,
                    durationFa = times.estimatedTime.fa,
                    durationEn = times.estimatedTime.en,
                    warning = times.warning,
                    transferCount = rows.count { it.isTransfer },
                    stationCount = rows.count { !it.isTransfer },
                    stationNames = rows.filter { !it.isTransfer }.map { it.stationNameEn }.distinct()
                )
            }.getOrNull()
            withContext(Dispatchers.Main) { completion(result) }
        }
    }

    // ---------------------------------------------------------------- guide

    fun guide(): List<GuideUi> = guideSections.map { GuideUi(titleFa = it.title, bodyFa = it.content.text) }

    // ---------------------------------------------------------------- mapping helpers

    private fun lineUi(line: Int): LineUi? {
        val mainEn = LineEndpoints.getEn(line, false) ?: return null
        val mainFa = LineEndpoints.getFa(line, false) ?: return null
        val branchEn = LineEndpoints.getEn(line, true)
        val branchFa = LineEndpoints.getFa(line, true)
        val hasBranch = LineEndpoints.hasBranch(line)
        return LineUi(
            number = line,
            colorHex = lineColorHex(line),
            mainStartFa = mainFa.first,
            mainEndFa = mainFa.second,
            mainStartEn = mainEn.first,
            mainEndEn = mainEn.second,
            branchStartFa = if (hasBranch) branchFa?.first else null,
            branchEndFa = if (hasBranch) branchFa?.second else null,
            branchStartEn = if (hasBranch) branchEn?.first else null,
            branchEndEn = if (hasBranch) branchEn?.second else null,
            hasBranch = hasBranch
        )
    }

    private fun stationUi(station: Station): StationUi = StationUi(
        name = station.name,
        fa = station.translations.fa,
        lineCsv = station.lines.joinToString(","),
        colorCsv = station.lines.joinToString(",") { lineColorHex(it) },
        latitude = runCatching { station.latitude }.getOrDefault(0.0),
        longitude = runCatching { station.longitude }.getOrDefault(0.0),
        disabled = station.disabled,
        address = station.address
    )

    private fun facilitiesOf(station: Station): List<FacilityUi> = listOf(
        FacilityUi("سرویس بهداشتی", "WC", "figure.stand", station.facilities.wc == true),
        FacilityUi("فست فود", "FAST FOOD", "fork.knife", station.facilities.fastFood == true),
        FacilityUi("خودپرداز", "ATM", "banknote", station.facilities.atm == true),
        FacilityUi("بقالی", "GROCERY", "cart.fill", station.facilities.groceryStore == true),
        FacilityUi("کافی شاپ", "COFFEE", "cup.and.saucer.fill", station.facilities.coffeeShop == true),
        FacilityUi("پارکینگ دوچرخه", "BIKE PARKING", "bicycle", station.facilities.bicycleParking == true),
        FacilityUi("صندلی انتظار", "WAITING CHAIR", "chair.fill", station.facilities.waitingChair == true),
        FacilityUi("نمازخانه", "PRAYER ROOM", "moon.fill", station.facilities.prayerRoom == true),
        FacilityUi("وای فای", "FREE WIFI", "wifi", station.facilities.freeWifi == true),
        FacilityUi("آسانسور", "ELEVATOR", "arrow.up.arrow.down.square.fill", station.accessibility.elevator == true),
        FacilityUi("مسیر نابینایان", "BLIND PATH", "figure.walk", station.accessibility.blindPath == true),
        FacilityUi("غذای سالم", "CLEAN FOOD", "leaf.fill", station.accessibility.cleanFood == true),
        FacilityUi("آتش نشانی", "FIRE SYSTEM", "flame.fill", station.safety.fireSuppressionSystem == true),
        FacilityUi("کپسول آتش نشانی", "EXTINGUISHER", "flame.circle.fill", station.safety.fireExtinguisher == true),
        FacilityUi("پلیس مترو", "METRO POLICE", "shield.fill", station.safety.metroPolice == true),
        FacilityUi("فروش بلیط اعتباری", "CREDIT TICKET", "creditcard.fill", station.safety.creditTicketSales == true),
        FacilityUi("دوربین", "CAMERA", "video.fill", station.safety.camera == true),
        FacilityUi("سطل زباله", "TRASH CAN", "trash.fill", station.safety.trashCan == true),
        FacilityUi("ممنوعیت سیگار", "NO SMOKING", "nosign", station.safety.smoking != true),
        FacilityUi("ورود حیوانات", "PETS ALLOWED", "pawprint.fill", station.safety.petsAllowed == true)
    )

    private fun busesOf(station: Station): List<BusUi> = station.nearbyBuses.map { bus ->
        BusUi(
            name = bus.name,
            distanceFa = bus.formattedDistanceFa,
            distanceEn = bus.formattedDistanceEn,
            lines = bus.lines.map { line ->
                val direction = if (line.displayLabel.isNotBlank()) " (${line.displayLabel})" else ""
                "خط ${line.line.toFarsiNumber()} — ${line.direction}$direction"
            }
        )
    }

    private fun lineColorHex(line: Int): String {
        val value = when (line) {
            1 -> COLOR_LINE_1
            2 -> COLOR_LINE_2
            3 -> COLOR_LINE_3
            4 -> COLOR_LINE_4
            5 -> COLOR_LINE_5
            6 -> COLOR_LINE_6
            7 -> COLOR_LINE_7
            else -> 0xFF888888
        }
        return (value and 0xFFFFFF).toString(16).padStart(6, '0')
    }

    private fun scheduleTitle(type: ScheduleType): String = when (type) {
        ScheduleType.SATURDAY_TO_WEDNESDAY -> "شنبه تا چهارشنبه"
        ScheduleType.THURSDAY -> "پنجشنبه"
        ScheduleType.FRIDAY -> "جمعه"
        ScheduleType.ALL_DAY -> "همه روزها"
        ScheduleType.SATURDAY_TO_THURSDAY -> "شنبه تا پنجشنبه"
        ScheduleType.HOLIDAYS_AND_FRIDAY -> "تعطیلات و جمعه"
    }

    private fun formatClock(fraction: Double): String = fractionToTime(fraction).take(5)

    private fun distanceFa(meters: Double): String =
        if (meters < 1000) "${meters.toInt().toFarsiNumber()} متر"
        else "${(meters / 100.0).toInt().toDouble().div(10).toString().toFarsiNumber()} کیلومتر"

    private fun distanceEn(meters: Double): String =
        if (meters < 1000) "${meters.toInt()} m" else "${(meters / 100.0).toInt() / 10.0} km"
}

// -------------------------------------------------------------------- exported models

class LineUi(
    val number: Int,
    val colorHex: String,
    val mainStartFa: String,
    val mainEndFa: String,
    val mainStartEn: String,
    val mainEndEn: String,
    val branchStartFa: String?,
    val branchEndFa: String?,
    val branchStartEn: String?,
    val branchEndEn: String?,
    val hasBranch: Boolean
)

class StationUi(
    val name: String,
    val fa: String,
    val lineCsv: String,
    val colorCsv: String,
    val latitude: Double,
    val longitude: Double,
    val disabled: Boolean,
    val address: String?
)

class StationDistanceUi(
    val station: StationUi,
    val distanceFa: String,
    val distanceEn: String
)

class FacilityUi(
    val titleFa: String,
    val titleEn: String,
    val symbol: String,
    val available: Boolean
)

class BusUi(
    val name: String,
    val distanceFa: String,
    val distanceEn: String,
    val lines: List<String>
)

class StationDetailUi(
    val station: StationUi,
    val facilities: List<FacilityUi>,
    val buses: List<BusUi>
)

class GeoPointUi(
    val latitude: Double,
    val longitude: Double
)

class CityLineUi(
    val line: Int,
    val colorHex: String,
    val branch: Boolean,
    val points: List<GeoPointUi>
)

class SchematicPointUi(
    val x: Double,
    val y: Double
)

class SchematicLineUi(
    val line: Int,
    val colorHex: String,
    val branch: Boolean,
    val points: List<SchematicPointUi>
)

class SchematicStationUi(
    val name: String,
    val fa: String,
    val x: Double,
    val y: Double,
    val lineCsv: String
)

class ScheduleDayUi(
    val typeId: Int,
    val titleFa: String,
    val isToday: Boolean,
    val times: List<String>,
    val nextTime: String?
)

class ScheduleDestinationUi(
    val destinationFa: String,
    val destinationEn: String,
    val days: List<ScheduleDayUi>
)

class PathRowUi(
    val isTransfer: Boolean,
    val line: Int,
    val colorHex: String,
    val titleFa: String,
    val titleEn: String,
    val stationNameEn: String,
    val stationNameFa: String,
    val isPassthrough: Boolean,
    val arrival: String
)

class PathResultUi(
    val rows: List<PathRowUi>,
    val durationFa: String,
    val durationEn: String,
    val warning: String?,
    val transferCount: Int,
    val stationCount: Int,
    val stationNames: List<String>
)

class GuideUi(
    val titleFa: String,
    val bodyFa: String
)
