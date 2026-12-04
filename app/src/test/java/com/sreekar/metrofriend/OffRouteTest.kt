package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.TripEvent
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OffRouteTest {
    private fun trip(from: String, to: String) = TripProgress(RoutePlanner.plan(from, to)!!).apply { start() }

    private fun TripProgress.at(id: String): List<TripEvent> {
        val station = MetroStations.require(id)
        return onLocation(station.latitude, station.longitude)
    }

    private fun TripProgress.offRouteAt(id: String): TripEvent.OffRoute? = at(id).filterIsInstance<TripEvent.OffRoute>().singleOrNull()

    private fun TripProgress.ride(vararg ids: String) = ids.forEach { assertTrue("Off route at $it", at(it).none { e -> e is TripEvent.OffRoute }) }

    @Test
    fun wentPastTheDestination() {
        val trip = trip("s-r-nagar", "ameerpet")
        trip.ride("ameerpet")
        assertTrue(trip.arrived)
        val event = trip.offRouteAt("panjagutta")!!
        assertEquals("panjagutta", event.station.id)
        assertEquals("ameerpet", event.destination.id)
        assertEquals("You are off your route", event.alert.title)
        assertEquals("You are at Panjagutta. Your last station on the route was Ameerpet.", event.alert.detail)
    }

    @Test
    fun stayedOnPastTheChange() {
        val trip = trip("s-r-nagar", "hitec-city")
        trip.ride("ameerpet")
        assertEquals("panjagutta", trip.offRouteAt("panjagutta")?.station?.id)
    }

    @Test
    fun tookTheWrongTrainAtTheChange() {
        val trip = trip("s-r-nagar", "hitec-city")
        trip.ride("ameerpet")
        val event = trip.offRouteAt("begumpet")!!
        assertEquals("begumpet", event.station.id)
        assertEquals("hitec-city", event.destination.id)
    }

    @Test
    fun wentBackTheWayYouCameAtTheChange() {
        val trip = trip("esi-hospital", "hitec-city")
        trip.ride("s-r-nagar", "ameerpet")
        assertEquals("s-r-nagar", trip.offRouteAt("s-r-nagar")?.station?.id)
    }

    @Test
    fun wrongDirectionAtTheStart() {
        val trip = trip("s-r-nagar", "panjagutta")
        assertEquals("esi-hospital", trip.offRouteAt("esi-hospital")?.station?.id)
    }

    @Test
    fun alertsOncePerStationAndAtMostTwice() {
        val trip = trip("s-r-nagar", "ameerpet")
        trip.ride("ameerpet")
        trip.offRouteAt("panjagutta")!!
        assertEquals(null, trip.offRouteAt("panjagutta"))
        trip.offRouteAt("irrum-manzil")!!
        assertEquals(null, trip.offRouteAt("khairatabad"))
    }

    @Test
    fun noRouteInTheNetworkGivesAFalseAlert() {
        val ids = MetroStations.all.map { it.id }
        for (from in ids) for (to in ids) {
            if (from == to) continue
            val trip = trip(from, to)
            trip.path.drop(1).forEach { station ->
                val events = trip.onLocation(station.latitude, station.longitude)
                assertTrue("$from to $to at ${station.name}", events.none { it is TripEvent.OffRoute })
            }
            assertTrue("$from to $to did not arrive", trip.arrived)
        }
    }
}
