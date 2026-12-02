package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.nearestTo
import com.sreekar.metrofriend.stations.nearestWithin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroStationsTest {
    @Test
    fun hasAll57StationsWithUniqueIds() {
        assertEquals(57, MetroStations.all.size)
        assertEquals(57, MetroStations.all.map { it.id }.toSet().size)
    }

    @Test
    fun lineCountsMatchTheNetwork() {
        assertEquals(27, MetroStations.all.count { MetroLine.RED in it.lines })
        assertEquals(23, MetroStations.all.count { MetroLine.BLUE in it.lines })
        assertEquals(10, MetroStations.all.count { MetroLine.GREEN in it.lines })
    }

    @Test
    fun interchangesAreOnTwoLines() {
        val interchanges = MetroStations.all.filter { it.lines.size > 1 }.map { it.id }.toSet()
        assertEquals(setOf("ameerpet", "mg-bus-station", "parade-grounds"), interchanges)
    }

    @Test
    fun allStationsAreInHyderabad() {
        MetroStations.all.forEach {
            assertTrue(it.name, it.latitude in 17.30..17.55 && it.longitude in 78.30..78.60)
        }
    }


    @Test
    fun distanceAndNearestStation() {
        val ameerpet = MetroStations.byId("ameerpet")!!
        val begumpet = MetroStations.byId("begumpet")!!
        val d = ameerpet.distanceMetersTo(begumpet.latitude, begumpet.longitude)
        assertTrue("$d", d in 1200.0..1500.0)
        assertEquals(ameerpet, MetroStations.all.nearestTo(ameerpet.latitude + 0.0005, ameerpet.longitude))
    }

    @Test
    fun nearestWithinIgnoresFarAwayLocations() {
        val ameerpet = MetroStations.byId("ameerpet")!!
        assertEquals(ameerpet, MetroStations.all.nearestWithin(ameerpet.latitude + 0.001, ameerpet.longitude, 10_000.0))
        assertEquals(null, MetroStations.all.nearestWithin(17.0, 78.0, 10_000.0))
    }
}
