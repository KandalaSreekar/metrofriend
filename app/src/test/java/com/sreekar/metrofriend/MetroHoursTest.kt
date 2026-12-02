package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroHours
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class MetroHoursTest {
    private fun ist(day: Int, hour: Int, minute: Int = 0) = ZonedDateTime.of(2026, 11, day, hour, minute, 0, 0, MetroHours.ZONE)

    @Test
    fun openBetweenSixAndTwentyThree() {
        assertFalse(MetroHours.isOpen(ist(27, 5, 59)))
        assertTrue(MetroHours.isOpen(ist(27, 6, 0)))
        assertTrue(MetroHours.isOpen(ist(27, 22, 59)))
        assertFalse(MetroHours.isOpen(ist(27, 23, 0)))
    }

    @Test
    fun nextChangeIsOpenOrClose() {
        assertEquals(ist(27, 6), MetroHours.nextChange(ist(27, 2)))
        assertEquals(ist(27, 23), MetroHours.nextChange(ist(27, 14)))
        assertEquals(ist(28, 6), MetroHours.nextChange(ist(27, 23, 30)))
    }

    @Test
    fun usesIndiaTimeForOtherZones() {
        val utc = ZonedDateTime.of(2026, 11, 27, 1, 0, 0, 0, ZoneId.of("UTC"))
        assertTrue(MetroHours.isOpen(utc))
    }
}
