package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.TripEvent
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutePlannerTest {
    @Test
    fun sameLineHasOneLeg() {
        val route = RoutePlanner.plan("miyapur", "ameerpet")!!
        assertEquals(1, route.legs.size)
        assertEquals(MetroLine.RED, route.legs[0].line)
        assertEquals(10, route.stops)
        assertEquals("l-b-nagar", route.legs[0].towards.id)
    }

    @Test
    fun miyapurToHitecCityChangesAtAmeerpet() {
        val route = RoutePlanner.plan("miyapur", "hitec-city")!!
        assertEquals(listOf(MetroLine.RED, MetroLine.BLUE), route.legs.map { it.line })
        assertEquals("ameerpet", route.legs[0].to.id)
        assertEquals("raidurg", route.legs[1].towards.id)
        assertEquals(1, route.transfers)
        assertEquals(route.stops + 1, route.path.size)
    }

    @Test
    fun jbsToLbNagarUsesGreenThenRed() {
        val route = RoutePlanner.plan("jbs", "l-b-nagar")!!
        assertEquals(listOf(MetroLine.GREEN, MetroLine.RED), route.legs.map { it.line })
        assertEquals("mg-bus-station", route.legs[0].to.id)
    }

    @Test
    fun reverseDirectionPointsToTheOtherTerminal() {
        val route = RoutePlanner.plan("raidurg", "nagole")!!
        assertEquals("nagole", route.legs.single().towards.id)
    }

    @Test
    fun everyStationPairHasARoute() {
        val ids = MetroStations.all.map { it.id }
        for (a in ids) for (b in ids) if (a != b) {
            val route = RoutePlanner.plan(a, b)
            assertTrue("$a -> $b", route != null && route.from.id == a && route.to.id == b && route.transfers <= 2)
        }
    }

    @Test
    fun sameStationHasNoRoute() {
        assertNull(RoutePlanner.plan("ameerpet", "ameerpet"))
    }

    @Test
    fun alertsFireHalfwayToTheTransferAndTheDestination() {
        val route = RoutePlanner.plan("s-r-nagar", "yusufguda")!!
        val trip = TripProgress(route)
        assertEquals(listOf("s-r-nagar", "ameerpet", "madhura-nagar", "yusufguda"), trip.path.map { it.id })
        assertTrue(trip.start().none { it is TripEvent.Alert })

        val start = MetroStations.require("s-r-nagar")
        val ameerpet = MetroStations.require("ameerpet")
        assertTrue(trip.onLocation(start.latitude * 0.7 + ameerpet.latitude * 0.3, start.longitude * 0.7 + ameerpet.longitude * 0.3).isEmpty())
        val halfway = trip.onLocation(start.latitude * 0.4 + ameerpet.latitude * 0.6, start.longitude * 0.4 + ameerpet.longitude * 0.6)
        assertEquals("ameerpet", halfway.filterIsInstance<TripEvent.Alert>().single().alert.station.id)

        val madhura = MetroStations.require("madhura-nagar")
        assertTrue(trip.onLocation(madhura.latitude, madhura.longitude).none { it is TripEvent.Alert })
        val yusufguda = MetroStations.require("yusufguda")
        val nearEnd = trip.onLocation(madhura.latitude * 0.4 + yusufguda.latitude * 0.6, madhura.longitude * 0.4 + yusufguda.longitude * 0.6)
        assertEquals("yusufguda", nearEnd.filterIsInstance<TripEvent.Alert>().single().alert.station.id)

        val atEnd = trip.onLocation(yusufguda.latitude, yusufguda.longitude)
        assertTrue(atEnd.single() is TripEvent.Arrived)
        assertTrue(trip.arrived)
    }

    @Test
    fun goingBackIsOffRouteAndProgressNeverGoesBack() {
        val route = RoutePlanner.plan("miyapur", "ameerpet")!!
        val trip = TripProgress(route)
        trip.start()
        val kukatpally = MetroStations.require("kukatpally")
        val progress = trip.onLocation(kukatpally.latitude, kukatpally.longitude).filterIsInstance<TripEvent.Progress>().single()
        assertEquals(3, trip.reachedIndex)
        assertEquals(3, progress.index)
        assertEquals(2, progress.missed)
        val jntu = MetroStations.require("jntu-college")
        assertEquals("jntu-college", trip.onLocation(jntu.latitude, jntu.longitude).filterIsInstance<TripEvent.OffRoute>().single().station.id)
        assertTrue(trip.onLocation(17.0, 78.0).isEmpty())
        assertEquals(3, trip.reachedIndex)
    }

    @Test
    fun missedAlertStationStillAlertsAtTransfer() {
        val route = RoutePlanner.plan("miyapur", "hitec-city")!!
        val trip = TripProgress(route)
        trip.start()
        val ameerpet = MetroStations.require("ameerpet")
        val events = trip.onLocation(ameerpet.latitude, ameerpet.longitude)
        assertEquals("ameerpet", events.filterIsInstance<TripEvent.Alert>().single().alert.station.id)
    }
}
