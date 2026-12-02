package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.TripEta
import com.sreekar.metrofriend.trip.TripEvent
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTimingTest {
    private val home = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!
    private val madhura = MetroStations.require("madhura-nagar")
    private val ameerpet = MetroStations.require("ameerpet")

    private fun TripProgress.at(fractionToAmeerpet: Double): List<TripEvent> = onLocation(
        madhura.latitude + (ameerpet.latitude - madhura.latitude) * fractionToAmeerpet,
        madhura.longitude + (ameerpet.longitude - madhura.longitude) * fractionToAmeerpet,
    )

    @Test
    fun transferAlertFiresWhenTheTrainLeavesTheStationBefore() {
        val trip = TripProgress(home)
        trip.start()
        assertTrue(trip.at(0.0).none { it is TripEvent.Alert })
        assertTrue(trip.at(0.2).none { it is TripEvent.Alert })
        val alert = trip.at(0.4).filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("ameerpet", alert.station.id)
    }

    @Test
    fun transferAlertDoesNotFireWhenMovingAwayFromTheNextStation() {
        val trip = TripProgress(home)
        trip.start()
        trip.at(0.0)
        assertTrue(trip.at(-0.5).none { it is TripEvent.Alert })
    }

    @Test
    fun arrivalTimeMatchesTheMeasuredRides() {
        val minutes = TripEta.remainingSeconds(home, 0) / 60.0
        assertEquals(41.0, minutes, 3.0)
        val fromAmeerpet = TripEta.remainingSeconds(home, home.path.indexOf(ameerpet)) / 60.0
        assertEquals(28.2, fromAmeerpet, 2.0)
    }

    @Test
    fun arrivalTimeShrinksAlongTheRouteAndIsZeroAtTheEnd() {
        val times = home.path.indices.map { TripEta.remainingSeconds(home, it) }
        assertEquals(times.sortedDescending(), times)
        assertEquals(0L, times.last())
    }
}
