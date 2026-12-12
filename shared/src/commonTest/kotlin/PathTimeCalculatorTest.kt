package com.ma.tehro

import com.ma.tehro.domain.common.BilingualName
import com.ma.tehro.domain.line.Station
import com.ma.tehro.domain.line.Translations
import com.ma.tehro.domain.path.PathStep
import com.ma.tehro.domain.path.PathTimeCalculator
import com.ma.tehro.domain.schedule.ScheduleType
import com.ma.tehro.domain.schedule.StationSchedule
import com.ma.tehro.domain.schedule.repository.ScheduleRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PathTimeCalculatorTest {

    private lateinit var calculator: PathTimeCalculator

    private val kahrizak = BilingualName("Kahrizak", "کهریزک")
    private val farhangsara = BilingualName("Farhangsara", "فرهنگسرا")
    private val sadeghiyeh = BilingualName("Tehran (Sadeghiyeh)", "صادقیه")

    private val line1Weekday = listOf(
        0.25, 0.26, 0.27, 0.28, 0.29, 0.30, // 06:00 - 07:12
        0.35, 0.36, 0.37, 0.38, 0.39, 0.40, // 08:24 - 09:36
        0.50, 0.51, 0.52, 0.53, 0.54, 0.55, // 12:00 - 13:12
        0.70, 0.71, 0.72, 0.73, 0.74, 0.75, // 16:48 - 18:00
        0.85, 0.86, 0.87, 0.88, 0.89, 0.90  // 20:24 - 21:36
    )

    @BeforeTest
    fun setup() {
        calculator = PathTimeCalculator(MockScheduleRepository())
    }

    @Test
    fun testBasicPathNoTransfer() = runTest {
        val path = listOf(
            PathStep.Transfer(line = 1, destination = kahrizak, station = "Tajrish"),
            PathStep.Station(station = station("Tajrish", "تجریش"), line = 1),
            PathStep.Station(station = station("Kahrizak", "کهریزک"), line = 1)
        )

        val result = calculator.calculate(
            path = path,
            transferDelay = 8,
            dayOfWeek = 3,
            currentTime = 0.25 // 06:00
        )

        assertEquals(2, result.stationTimes.size)
        assertEquals(0.25, result.stationTimes.first { it.stationName == "Tajrish" }.time)
        assertEquals(0.25, result.stationTimes.first { it.stationName == "Kahrizak" }.time)
        assertEquals("0 MIN", result.estimatedTime.en)
        assertNull(result.warning)
    }

    @Test
    fun testTransferAddsDelayBeforeSecondLine() = runTest {
        val path = listOf(
            PathStep.Transfer(line = 1, destination = kahrizak, station = "Tajrish"),
            PathStep.Station(station = station("Tajrish", "تجریش"), line = 1),
            PathStep.Station(station = station("Imam Khomeini", "امام خمینی"), line = 1),
            PathStep.Transfer(line = 2, destination = farhangsara, station = "Imam Khomeini"),
            PathStep.Station(station = station("Imam Khomeini", "امام خمینی"), line = 2),
            PathStep.Station(station = station("Shahid Beheshti", "شهید بهشتی"), line = 2),
            PathStep.Station(station = station("Farhangsara", "فرهنگسرا"), line = 2)
        )

        val result = calculator.calculate(
            path = path,
            transferDelay = 8,
            dayOfWeek = 3,
            currentTime = 0.25
        )

        assertEquals(5, result.stationTimes.size)

        val lastFirstLine = result.stationTimes.last { it.line == 1 }.time
        val firstSecondLine = result.stationTimes.first { it.line == 2 }.time
        val transferMinutes = (firstSecondLine - lastFirstLine) * 24 * 60
        assertTrue(
            transferMinutes >= 8,
            "expected at least 8 minutes between lines, got $transferMinutes"
        )

        assertTrue(result.estimatedTime.en.contains("MIN") || result.estimatedTime.en.contains("HOUR"))
    }

    @Test
    fun testAfterLastTrainFallsBackToFirstTrainAndWarns() = runTest {
        val path = listOf(
            PathStep.Transfer(line = 1, destination = kahrizak, station = "Tajrish"),
            PathStep.Station(station = station("Tajrish", "تجریش"), line = 1),
            PathStep.Station(station = station("Kahrizak", "کهریزک"), line = 1)
        )

        val result = calculator.calculate(
            path = path,
            transferDelay = 8,
            dayOfWeek = 3,
            currentTime = 0.99 // 23:45, after the last train
        )

        val first = result.stationTimes.first { it.stationName == "Tajrish" }
        assertEquals(0.25, first.time)
        assertNotNull(result.warning)
    }

    @Test
    fun testDifferentStartTimesProduceTimes() = runTest {
        val path = listOf(
            PathStep.Transfer(line = 1, destination = kahrizak, station = "Tajrish"),
            PathStep.Station(station = station("Tajrish", "تجریش"), line = 1),
            PathStep.Station(station = station("Kahrizak", "کهریزک"), line = 1)
        )

        listOf(0.23, 0.30, 0.50, 0.70, 0.85, 0.95).forEach { time ->
            val result = calculator.calculate(
                path = path,
                transferDelay = 8,
                dayOfWeek = 3,
                currentTime = time
            )
            assertTrue(result.stationTimes.isNotEmpty(), "no station times for start $time")
        }
    }

    @Test
    fun testEmptyPathReturnsEmptyResult() = runTest {
        val result = calculator.calculate(
            path = emptyList(),
            transferDelay = 8,
            dayOfWeek = 3,
            currentTime = 0.25
        )

        assertTrue(result.stationTimes.isEmpty())
        assertEquals("0 MIN", result.estimatedTime.en)
        assertNull(result.warning)
    }

    private fun station(nameEn: String, nameFa: String): Station {
        return Station(
            name = nameEn,
            translations = Translations(fa = nameFa),
            lines = listOf(1, 2),
            positionsInLine = emptyList()
        )
    }

    private inner class MockScheduleRepository : ScheduleRepository {
        override suspend fun getByStation(
            stationName: String,
            lineNum: Int,
            isBranch: Boolean
        ): List<StationSchedule> = when (stationName) {
            "Tajrish" -> listOf(schedule(kahrizak, line1Weekday))
            "Imam Khomeini" -> listOf(
                schedule(kahrizak, listOf(0.28, 0.32, 0.36, 0.40)),
                schedule(farhangsara, listOf(0.29, 0.33, 0.37, 0.41))
            )
            "Shahid Beheshti" -> listOf(
                schedule(farhangsara, listOf(0.31, 0.35, 0.39, 0.43))
            )
            "Farhangsara" -> listOf(
                schedule(farhangsara, listOf(0.33, 0.37, 0.41, 0.45)),
                schedule(sadeghiyeh, listOf(0.34, 0.38, 0.42, 0.46))
            )
            "Kahrizak" -> listOf(schedule(kahrizak, line1Weekday))
            else -> listOf(schedule(kahrizak, line1Weekday))
        }

        private fun schedule(
            destination: BilingualName,
            times: List<Double>
        ): StationSchedule = StationSchedule(
            destination = destination,
            timetable = mapOf(ScheduleType.SATURDAY_TO_WEDNESDAY to times)
        )
    }
}
