package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.FileEventLog
import com.sreekar.metrofriend.stations.GeofenceRadius
import com.sreekar.metrofriend.stations.MetroStations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FieldFixesTest {
    @Test
    fun mostStationsGetTheFullRadiusAndCloseOnesGetLess() {
        val ameerpet = MetroStations.require("ameerpet")
        val omc = MetroStations.require("osmania-medical-college")
        assertEquals(GeofenceRadius.MAX_METERS, GeofenceRadius.of(ameerpet), 0.001)
        assertTrue(GeofenceRadius.of(omc) < GeofenceRadius.MAX_METERS)
        assertTrue(GeofenceRadius.smallest > 150.0)
    }

    @Test
    fun noTwoCirclesOverlap() {
        val stations = MetroStations.all
        for (i in stations.indices) for (j in i + 1 until stations.size) {
            val a = stations[i]
            val b = stations[j]
            val gap = a.distanceMetersTo(b.latitude, b.longitude) - GeofenceRadius.of(a) - GeofenceRadius.of(b)
            assertTrue("${a.name} - ${b.name}: gap $gap m", gap > 0)
        }
    }

    @Test
    fun eventLogKeepsEntriesAcrossRestartsAndDropsOldOnes() {
        val file = File.createTempFile("event-log", ".tsv").apply { deleteOnExit() }
        var now = 1_000_000_000_000L
        val log = FileEventLog(file) { now }
        log.add("ENTER", "Entered Ameerpet\twith tab")
        now += 1000
        log.add("BUBBLE", "Bubble shown")
        assertEquals(2, FileEventLog(file) { now }.entries.value.size)
        assertEquals("Entered Ameerpet with tab", FileEventLog(file) { now }.entries.value.first().message)

        now += FileEventLog.MAX_AGE_MS + 1
        val later = FileEventLog(file) { now }
        assertTrue(later.entries.value.isEmpty())
    }

    @Test
    fun eventLogKeepsOnlyTheNewestEntries() {
        val file = File.createTempFile("event-log", ".tsv").apply { deleteOnExit() }
        var now = 1_000_000_000_000L
        val log = FileEventLog(file) { now }
        repeat(FileEventLog.MAX_ENTRIES + 300) {
            now += 1
            log.add("TEST", "entry $it")
        }
        val reloaded = FileEventLog(file) { now }.entries.value
        assertTrue(reloaded.size <= FileEventLog.MAX_ENTRIES + 200)
        assertEquals("entry ${FileEventLog.MAX_ENTRIES + 299}", reloaded.last().message)
    }
}
