package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.StopReminder
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.TripEvent
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopReminderTest {
    private val home = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!

    private fun TripProgress.arriveAt(id: String): List<TripEvent> {
        val station = MetroStations.require(id)
        return onLocation(station.latitude, station.longitude)
    }

    @Test
    fun reminderFiresWhenTheTrainReachesTheStation() {
        val trip = TripProgress(home, StopReminder("mg-bus-station", "Call Sister", "+91 98765 43210"))
        trip.start()
        assertTrue(trip.arriveAt("osmania-medical-college").none { it is TripEvent.Alert })

        val alert = trip.arriveAt("mg-bus-station").filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("At MG Bus Station", alert.title)
        assertEquals("Call Sister.", alert.detail)
        assertEquals("+91 98765 43210", alert.call)
        assertNull(alert.transfer)
    }

    @Test
    fun reminderStillFiresWhenGpsMissedTheStation() {
        val trip = TripProgress(home, StopReminder("mg-bus-station", "Call Sister"))
        trip.start()
        trip.arriveAt("osmania-medical-college")
        val alert = trip.arriveAt("malakpet").filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("mg-bus-station", alert.station.id)
        assertNull(alert.call)
    }

    @Test
    fun reminderAndTransferAlertFireSeparately() {
        val trip = TripProgress(home, StopReminder("madhura-nagar", "Call Sister!", "123"))
        trip.start()
        trip.arriveAt("yusufguda")
        val atMadhura = trip.arriveAt("madhura-nagar").filterIsInstance<TripEvent.Alert>().single().alert
        assertEquals("Call Sister!", atMadhura.detail)
        val madhura = MetroStations.require("madhura-nagar")
        val ameerpet = MetroStations.require("ameerpet")
        val halfway = trip.onLocation(madhura.latitude * 0.4 + ameerpet.latitude * 0.6, madhura.longitude * 0.4 + ameerpet.longitude * 0.6)
        assertEquals("ameerpet", halfway.filterIsInstance<TripEvent.Alert>().single().alert.station.id)
        assertEquals(3, trip.alerts.size)
    }

    @Test
    fun reminderOffTheRouteOrAtTheEndsIsIgnored() {
        assertEquals(2, TripProgress(home, StopReminder("miyapur", "Call")).alerts.size)
        assertEquals(3, TripProgress(home, StopReminder("ameerpet", "Call")).alerts.size)
        assertEquals(2, TripProgress(home, StopReminder("chaitanyapuri", "Call")).alerts.size)
        assertEquals(2, TripProgress(home, StopReminder("durgam-cheruvu", "Call")).alerts.size)
        assertEquals(2, TripProgress(home, StopReminder("mg-bus-station", "  ")).alerts.size)
    }
}
