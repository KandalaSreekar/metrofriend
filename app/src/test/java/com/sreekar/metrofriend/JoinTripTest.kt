package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.StopReminder
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.RoutePosition
import com.sreekar.metrofriend.trip.TripEvent
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JoinTripTest {
    private val home = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!

    @Test
    fun locateBetweenStationsPicksUpcomingStationAsNext() {
        val madhapur = MetroStations.require("madhapur")
        val peddamma = MetroStations.require("peddamma-gudi")
        val midLat = (madhapur.latitude + peddamma.latitude) / 2.0
        val midLng = (madhapur.longitude + peddamma.longitude) / 2.0

        val match = RoutePosition.locate(home, midLat, midLng)
        assertNotNull(match)
        assertEquals(1, match!!.startIndex)
        assertEquals(2, match.nextIndex)
        assertEquals("peddamma-gudi", home.path[match.nextIndex].id)
        assertFalse(match.alreadyAtDestination)
    }

    @Test
    fun locateAtIntermediateStationAdvancesToNextStop() {
        val madhapur = MetroStations.require("madhapur")
        val match = RoutePosition.locate(home, madhapur.latitude, madhapur.longitude)
        assertNotNull(match)
        assertEquals(1, match!!.startIndex)
        assertEquals(2, match.nextIndex)
        assertEquals("peddamma-gudi", home.path[match.nextIndex].id)
        assertFalse(match.alreadyAtDestination)
    }

    @Test
    fun locateAtDestinationMarksAlreadyAtDestination() {
        val dest = MetroStations.require("chaitanyapuri")
        val match = RoutePosition.locate(home, dest.latitude, dest.longitude)
        assertNotNull(match)
        assertTrue(match!!.alreadyAtDestination)
        assertEquals(home.path.lastIndex, match.nextIndex)
    }

    @Test
    fun locateFarFromRouteReturnsNull() {
        val miyapur = MetroStations.require("miyapur")
        assertNull(RoutePosition.locate(home, miyapur.latitude, miyapur.longitude))
    }

    @Test
    fun midTripStartBeginsAtSelectedStationAndKeepsUpcomingAlerts() {
        val madhuraIndex = home.path.indexOfFirst { it.id == "madhura-nagar" }
        val trip = TripProgress(home, startIndex = madhuraIndex)
        val startEvents = trip.start()
        val progress = startEvents.filterIsInstance<TripEvent.Progress>().single()
        assertEquals("madhura-nagar", progress.current.id)
        assertEquals("ameerpet", progress.next?.id)
        assertEquals(home.path.lastIndex - madhuraIndex, progress.stopsLeft)
        assertEquals(0, progress.missed)
        assertTrue(startEvents.none { it is TripEvent.Alert })

        // Moving halfway from Madhura Nagar to Ameerpet fires the Ameerpet transfer alert.
        val madhura = MetroStations.require("madhura-nagar")
        val ameerpet = MetroStations.require("ameerpet")
        val approachEvents = trip.onLocation(
            (madhura.latitude + ameerpet.latitude) / 2.0,
            (madhura.longitude + ameerpet.longitude) / 2.0,
        )
        val alert = approachEvents.filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("ameerpet", alert.station.id)
    }

    @Test
    fun midTripStartAfterTransferSkipsPassedTransferAlertAndFiresDestinationAlert() {
        val panjaguttaIndex = home.path.indexOfFirst { it.id == "panjagutta" }
        val trip = TripProgress(home, startIndex = panjaguttaIndex)
        val startEvents = trip.start()
        assertTrue(startEvents.none { it is TripEvent.Alert })

        // Arriving at Dilsukh Nagar and leaving towards Chaitanyapuri fires the destination alert.
        val dilsukh = MetroStations.require("dilsukh-nagar")
        val chaitanya = MetroStations.require("chaitanyapuri")
        assertTrue(trip.onLocation(dilsukh.latitude, dilsukh.longitude).none { it is TripEvent.Alert })
        val approachEvents = trip.onLocation(
            (dilsukh.latitude + chaitanya.latitude) / 2.0,
            (dilsukh.longitude + chaitanya.longitude) / 2.0,
        )
        val alert = approachEvents.filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("chaitanyapuri", alert.station.id)
    }

    @Test
    fun midTripStartSkipsPastReminderAndKeepsFutureReminder() {
        val pastReminder = StopReminder("madhapur", "Call home")
        val yusufgudaIndex = home.path.indexOfFirst { it.id == "yusufguda" }
        val tripPast = TripProgress(home, reminder = pastReminder, startIndex = yusufgudaIndex)
        assertTrue(tripPast.start().none { it is TripEvent.Alert })

        val futureReminder = StopReminder("dilsukh-nagar", "Call home")
        val tripFuture = TripProgress(home, reminder = futureReminder, startIndex = yusufgudaIndex)
        assertTrue(tripFuture.start().none { it is TripEvent.Alert })
        val dilsukh = MetroStations.require("dilsukh-nagar")
        val events = tripFuture.onLocation(dilsukh.latitude, dilsukh.longitude)
        val alert = events.filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("dilsukh-nagar", alert.station.id)
    }
}
