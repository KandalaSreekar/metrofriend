package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.MetroTimetable
import com.sreekar.metrofriend.stations.ServiceDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroTimetableTest {
    @Test
    fun slotsCoverServiceHoursWithoutGaps() {
        MetroLine.entries.forEach { line ->
            ServiceDay.entries.forEach { day ->
                val slots = MetroTimetable.slots(line, day)
                assertEquals("$line $day start", MetroTimetable.SERVICE_START_MINUTE, slots.first().startMinute)
                assertEquals("$line $day end", MetroTimetable.SERVICE_END_MINUTE, slots.last().endMinute)
                slots.zipWithNext().forEach { (a, b) -> assertEquals("$line $day gap", a.endMinute, b.startMinute) }
            }
        }
    }

    @Test
    fun headwayAtPeakAndOutsideHours() {
        assertEquals(264, MetroTimetable.headwaySecondsAt(MetroLine.RED, ServiceDay.WEEKDAY, 8 * 60))
        assertEquals(223, MetroTimetable.headwaySecondsAt(MetroLine.BLUE, ServiceDay.WEEKDAY, 18 * 60 + 30))
        assertEquals(720, MetroTimetable.headwaySecondsAt(MetroLine.GREEN, ServiceDay.SUNDAY, 12 * 60))
        assertNull(MetroTimetable.headwaySecondsAt(MetroLine.RED, ServiceDay.WEEKDAY, 23 * 60 + 30))
        assertNull(MetroTimetable.headwaySecondsAt(MetroLine.RED, ServiceDay.WEEKDAY, 5 * 60))
    }

    @Test
    fun peakPeriodsMergeNeighbouringSlots() {
        assertEquals(listOf(8 * 60..11 * 60 + 30, 17 * 60..20 * 60 + 30), MetroTimetable.peakPeriods(MetroLine.BLUE, ServiceDay.WEEKDAY))
        assertEquals(listOf(9 * 60..20 * 60 + 30), MetroTimetable.peakPeriods(MetroLine.RED, ServiceDay.SUNDAY))
        assertEquals(emptyList<IntRange>(), MetroTimetable.peakPeriods(MetroLine.GREEN, ServiceDay.WEEKDAY))
    }

    @Test
    fun firstLastStationsExistOnTheirLine() {
        MetroTimetable.firstLast.forEach { train ->
            val from = assertNotNullStation(train.fromStationId)
            val to = assertNotNullStation(train.towardsStationId)
            assertTrue(train.fromStationId, train.line in from.lines)
            assertTrue(train.towardsStationId, train.line in to.lines)
            assertTrue(train.lastMinute > train.firstMinute)
        }
    }

    private fun assertNotNullStation(id: String) = MetroStations.byId(id).also { assertNotNull(id, it) }!!
}
