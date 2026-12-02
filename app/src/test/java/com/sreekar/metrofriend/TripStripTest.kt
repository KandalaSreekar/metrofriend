package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.TripStrip
import org.junit.Assert.assertEquals
import org.junit.Test

class TripStripTest {
    private val home = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!

    @Test
    fun legsFollowTheLinesOfTheRoute() {
        val strip = TripStrip.of(home, home.from)
        assertEquals(listOf(TripStrip.Leg(MetroLine.BLUE, 7), TripStrip.Leg(MetroLine.RED, 14)), strip.legs)
        assertEquals(21, strip.total)
        assertEquals(listOf(7), strip.transfers)
        assertEquals(0, strip.position)
    }

    @Test
    fun positionIsTheStopIndexOfTheCurrentStation() {
        assertEquals(6, TripStrip.of(home, MetroStations.require("madhura-nagar")).position)
        assertEquals(21, TripStrip.of(home, home.to).position)
    }

    @Test
    fun currentLineChangesAfterTheTransfer() {
        assertEquals(MetroLine.BLUE, TripStrip.of(home, MetroStations.require("madhura-nagar")).currentLine)
        assertEquals(MetroLine.RED, TripStrip.of(home, MetroStations.require("ameerpet")).currentLine)
        assertEquals(MetroLine.RED, TripStrip.of(home, home.to).currentLine)
    }

    @Test
    fun directRouteHasNoTransfers() {
        val direct = RoutePlanner.plan("miyapur", "ameerpet")!!
        val strip = TripStrip.of(direct, direct.from)
        assertEquals(emptyList<Int>(), strip.transfers)
        assertEquals(MetroLine.RED, strip.currentLine)
    }

    @Test
    fun stationOffTheRouteFallsBackToTheStart() {
        assertEquals(0, TripStrip.of(home, MetroStations.require("miyapur")).position)
    }
}
