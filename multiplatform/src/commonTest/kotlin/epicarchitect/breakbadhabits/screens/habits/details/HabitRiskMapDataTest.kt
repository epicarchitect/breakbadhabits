package epicarchitect.breakbadhabits.screens.habits.details

import epicarchitect.breakbadhabits.database.HabitEventRecord
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

class HabitRiskMapDataTest {

    private val timeZone = TimeZone.UTC
    private val now = LocalDateTime(year = 2026, month = 12, day = 31, hour = 12, minute = 0)
        .toInstant(
            timeZone = timeZone,
            onTransition = TransitionHandler.USE_OFFSET_BEFORE,
        )

    @Test
    fun doesNotRequireFourteenDayHistory() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 29, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 29, hour = 11, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 30, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 31, hour = 9, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 31, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))

        assertEquals(expected = 2, actual = riskMap.highlightedCells.size)
    }

    @Test
    fun highlightsRepeatedZone() {
        val friday = LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 0)
        val records = listOf(
            record(friday),
            record(friday),
            record(LocalDateTime(year = 2026, month = 12, day = 18, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 18, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 19, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val fridayEveningIndex = 2 * 7 + friday.dayOfWeek.ordinal

        assertEquals(expected = 4, actual = riskMap.highlightedCells[fridayEveningIndex])
        assertEquals(expected = 1, actual = riskMap.highlightedCells.size)
    }

    @Test
    fun highlightsSingleDateClusterWhenItHasTwoEvents() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 10, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 10, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 12, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 13, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val singleDateIndex = 2 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 10,
            hour = 20,
            minute = 0,
        ).dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[singleDateIndex])
        assertEquals(expected = 1, actual = riskMap.highlightedCells.size)
    }

    @Test
    fun prefersMoreDistinctDatesWhenCountsTie() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 15, hour = 14, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 22, hour = 14, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 16, hour = 14, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 16, hour = 15, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 17, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val twoDatesIndex = 1 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 15,
            hour = 14,
            minute = 0,
        ).dayOfWeek.ordinal
        val oneDateIndex = 1 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 16,
            hour = 14,
            minute = 0,
        ).dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[twoDatesIndex])
        assertEquals(expected = 2, actual = riskMap.highlightedCells[oneDateIndex])
        assertEquals(
            expected = listOf(twoDatesIndex, oneDateIndex),
            actual = riskMap.highlightedCells.keys.toList(),
        )
    }

    @Test
    fun ignoresEventsOlderThanNinetyDays() {
        val oldRecords = listOf(
            recordWithCount(
                dateTime = LocalDateTime(year = 2026, month = 9, day = 15, hour = 8, minute = 0),
                count = 5,
            ),
            recordWithCount(
                dateTime = LocalDateTime(year = 2026, month = 9, day = 22, hour = 8, minute = 0),
                count = 5,
            ),
        )
        val recentRecords = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 18, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 18, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 19, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(
            buildHabitRiskMapData(records = oldRecords + recentRecords, timeZone = timeZone, currentTime = now),
        )
        val oldMorningIndex = 0 * 7 + LocalDateTime(
            year = 2026,
            month = 9,
            day = 15,
            hour = 8,
            minute = 0,
        ).dayOfWeek.ordinal

        assertFalse(oldMorningIndex in riskMap.highlightedCells)
    }

    @Test
    fun keepsOnlyTopFiveZones() {
        val monday = LocalDate(year = 2026, month = 11, day = 2)
        val records = (0..5).flatMap { dayOffset ->
            val firstDate = monday.plus(DatePeriod(days = dayOffset))
            val secondDate = firstDate.plus(DatePeriod(days = 7))
            listOf(
                record(LocalDateTime(date = firstDate, time = LocalTime(hour = 20, minute = 0))),
                record(LocalDateTime(date = secondDate, time = LocalTime(hour = 20, minute = 0))),
            )
        }

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val eveningIndices = (14..19).toList()

        assertEquals(expected = 5, actual = riskMap.highlightedCells.size)
        assertTrue(riskMap.highlightedCells.keys.containsAll(eveningIndices.take(5)))
        assertFalse(eveningIndices.last() in riskMap.highlightedCells)
    }

    @Test
    fun includesEventsExactlyAtNinetyDayBoundary() {
        val boundaryDateTime = (now - 90.days).toLocalDateTime(timeZone)
        val records = listOf(
            recordWithCount(dateTime = boundaryDateTime, count = 2),
            record(LocalDateTime(year = 2026, month = 11, day = 10, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 11, day = 11, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 11, day = 12, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val boundaryIndex = 1 * 7 + boundaryDateTime.dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[boundaryIndex])
    }

    @Test
    fun excludesEventsJustBeforeNinetyDayBoundary() {
        val oldDateTime = (now - 90.days - 1.seconds).toLocalDateTime(timeZone)
        val records = listOf(
            recordWithCount(dateTime = oldDateTime, count = 100),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 18, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 18, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 19, hour = 10, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val oldIndex = 0 * 7 + oldDateTime.dayOfWeek.ordinal

        assertFalse(oldIndex in riskMap.highlightedCells)
    }

    @Test
    fun usesSixAsMorningAndMidnightAsNight() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 7, hour = 5, minute = 59)),
            record(LocalDateTime(year = 2026, month = 12, day = 14, hour = 0, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 8, hour = 6, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 15, hour = 6, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 9, hour = 23, minute = 59)),
            record(LocalDateTime(year = 2026, month = 12, day = 16, hour = 23, minute = 59)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val nightIndex = 3 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 7,
            hour = 5,
            minute = 59,
        ).dayOfWeek.ordinal
        val morningIndex = 0 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 8,
            hour = 6,
            minute = 0,
        ).dayOfWeek.ordinal
        val eveningIndex = 2 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 9,
            hour = 23,
            minute = 59,
        ).dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[nightIndex])
        assertEquals(expected = 2, actual = riskMap.highlightedCells[morningIndex])
        assertEquals(expected = 2, actual = riskMap.highlightedCells[eveningIndex])
        assertFalse(
            1 * 7 + LocalDateTime(
                year = 2026,
                month = 12,
                day = 7,
                hour = 5,
                minute = 59,
            ).dayOfWeek.ordinal in riskMap.highlightedCells,
        )
    }

    @Test
    fun usesTwelveAsDayAndEighteenAsEvening() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 7, hour = 11, minute = 59)),
            record(LocalDateTime(year = 2026, month = 12, day = 14, hour = 11, minute = 59)),
            record(LocalDateTime(year = 2026, month = 12, day = 8, hour = 12, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 15, hour = 17, minute = 59)),
            record(LocalDateTime(year = 2026, month = 12, day = 9, hour = 18, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 16, hour = 18, minute = 0)),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
        val morningIndex = 0 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 7,
            hour = 11,
            minute = 59,
        ).dayOfWeek.ordinal
        val dayIndex = 1 * 7 + LocalDateTime(year = 2026, month = 12, day = 8, hour = 12, minute = 0).dayOfWeek.ordinal
        val eveningIndex = 2 * 7 + LocalDateTime(
            year = 2026,
            month = 12,
            day = 9,
            hour = 18,
            minute = 0,
        ).dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[morningIndex])
        assertEquals(expected = 2, actual = riskMap.highlightedCells[dayIndex])
        assertEquals(expected = 2, actual = riskMap.highlightedCells[eveningIndex])
        assertFalse(
            3 * 7 + LocalDateTime(
                year = 2026,
                month = 12,
                day = 7,
                hour = 11,
                minute = 59,
            ).dayOfWeek.ordinal in riskMap.highlightedCells,
        )
    }

    @Test
    fun usesLocalDateNearMidnight() {
        val zone = TimeZoneContext.System.get("Pacific/Pago_Pago")
        val zoneNow = LocalDateTime(year = 2026, month = 12, day = 20, hour = 12, minute = 0)
            .toInstant(
                timeZone = zone,
                onTransition = TransitionHandler.USE_OFFSET_BEFORE,
            )
        val lateEvening = LocalDateTime(year = 2026, month = 12, day = 10, hour = 23, minute = 30)
        val records = listOf(
            recordAt(dateTime = lateEvening, zone = zone),
            recordAt(dateTime = lateEvening, zone = zone),
            recordAt(dateTime = LocalDateTime(year = 2026, month = 12, day = 11, hour = 10, minute = 0), zone = zone),
            recordAt(dateTime = LocalDateTime(year = 2026, month = 12, day = 12, hour = 10, minute = 0), zone = zone),
            recordAt(dateTime = LocalDateTime(year = 2026, month = 12, day = 13, hour = 10, minute = 0), zone = zone),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = zone, currentTime = zoneNow))
        val expectedIndex = 2 * 7 + lateEvening.dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[expectedIndex])
    }

    @Test
    fun usesLocalTimeAcrossDaylightSavingTransition() {
        val zone = TimeZoneContext.System.get("America/New_York")
        val zoneNow = LocalDateTime(year = 2026, month = 3, day = 15, hour = 12, minute = 0)
            .toInstant(
                timeZone = zone,
                onTransition = TransitionHandler.USE_OFFSET_BEFORE,
            )
        val beforeTransition = LocalDateTime(year = 2026, month = 3, day = 8, hour = 1, minute = 30)
        val afterTransition = LocalDateTime(year = 2026, month = 3, day = 8, hour = 3, minute = 30)
        val records = listOf(
            recordAt(dateTime = beforeTransition, zone = zone),
            recordAt(dateTime = afterTransition, zone = zone),
            recordAt(dateTime = LocalDateTime(year = 2026, month = 3, day = 9, hour = 10, minute = 0), zone = zone),
            recordAt(dateTime = LocalDateTime(year = 2026, month = 3, day = 10, hour = 10, minute = 0), zone = zone),
            recordAt(dateTime = LocalDateTime(year = 2026, month = 3, day = 11, hour = 10, minute = 0), zone = zone),
        )

        val riskMap = assertNotNull(buildHabitRiskMapData(records = records, timeZone = zone, currentTime = zoneNow))
        val expectedIndex = 3 * 7 + beforeTransition.dayOfWeek.ordinal

        assertEquals(expected = 2, actual = riskMap.highlightedCells[expectedIndex])
    }

    @Test
    fun returnsNullWithoutFiveEvents() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 10, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 10, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 10, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 12, hour = 10, minute = 0)),
        )

        assertNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
    }

    @Test
    fun returnsNullWithoutThreeSlipDays() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 12, day = 10, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 10, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 0)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 20, minute = 30)),
            record(LocalDateTime(year = 2026, month = 12, day = 11, hour = 21, minute = 0)),
        )

        assertNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
    }

    @Test
    fun returnsNullWhenNoZoneHasTwoEvents() {
        val records = (7..11).map { day ->
            record(LocalDateTime(year = 2026, month = 12, day = day, hour = 20, minute = 0))
        }

        assertNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
    }

    @Test
    fun returnsNullWhenAllEventsAreOutsideWindow() {
        val records = listOf(
            record(LocalDateTime(year = 2026, month = 9, day = 15, hour = 8, minute = 0)),
            record(LocalDateTime(year = 2026, month = 9, day = 15, hour = 9, minute = 0)),
            record(LocalDateTime(year = 2026, month = 9, day = 22, hour = 8, minute = 0)),
        )

        assertNull(buildHabitRiskMapData(records = records, timeZone = timeZone, currentTime = now))
    }

    private fun record(dateTime: LocalDateTime) = recordAt(dateTime = dateTime, zone = timeZone)

    private fun recordWithCount(
        dateTime: LocalDateTime,
        count: Int,
    ) = recordAt(dateTime = dateTime, zone = timeZone, count = count)

    private fun recordAt(
        dateTime: LocalDateTime,
        zone: TimeZone,
    ) = recordAt(dateTime = dateTime, zone = zone, count = 1)

    private fun recordAt(
        dateTime: LocalDateTime,
        zone: TimeZone,
        count: Int,
    ): HabitEventRecord {
        val instant = dateTime.toInstant(
            timeZone = zone,
            onTransition = TransitionHandler.USE_OFFSET_BEFORE,
        )
        return HabitEventRecord(
            id = Uuid.random(),
            habitId = Uuid.random(),
            startTime = instant,
            endTime = instant + 1.hours,
            eventCount = count,
            comment = "",
        )
    }
}
