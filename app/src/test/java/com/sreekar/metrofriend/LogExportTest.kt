package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.LogEntry
import com.sreekar.metrofriend.data.LogExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class LogExportTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(hour: Int, minute: Int, second: Int = 0) =
        ZonedDateTime.of(2026, 11, 27, hour, minute, second, 0, zone).toInstant().toEpochMilli()

    @Test
    fun fileNameHasDateAndTime() {
        assertEquals("metrofriend-log-2026-11-27-2105.txt", LogExport.fileName(at(21, 5), zone))
    }

    @Test
    fun textHasHeaderAndEntriesOldestFirst() {
        val entries = listOf(
            LogEntry(at(21, 14, 30), "STATION", "At Madhura Nagar, stop 1 of 21."),
            LogEntry(at(21, 10, 0), "TRIP", "Trip started: Durgam Cheruvu to Chaitanyapuri, 21 stops."),
        )
        val text = LogExport.render(entries, listOf("MetroFriend 0.1.4 on OnePlus CPH2467"), at(22, 0), zone)
        val lines = text.lines()
        assertEquals("MetroFriend 0.1.4 on OnePlus CPH2467", lines[0])
        assertEquals("Exported: 2026-11-27 22:00:00 (Asia/Kolkata)", lines[1])
        assertEquals("Entries: 2, oldest first", lines[2])
        assertEquals("2026-11-27 21:10:00  TRIP     Trip started: Durgam Cheruvu to Chaitanyapuri, 21 stops.", lines[4])
        assertEquals("2026-11-27 21:14:30  STATION  At Madhura Nagar, stop 1 of 21.", lines[5])
        assertTrue(text.endsWith("\n"))
    }
}
