package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.ReviewRules
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTest {
    private fun trip(from: String, to: String) = TripProgress(RoutePlanner.plan(from, to)!!).apply { start() }

    private fun TripProgress.at(id: String) {
        val station = MetroStations.require(id)
        onLocation(station.latitude, station.longitude)
    }

    @Test
    fun arrivingWithNoOffRouteAlertIsAGoodTrip() {
        val trip = trip("s-r-nagar", "hitec-city")
        trip.path.drop(1).forEach { trip.at(it.id) }
        assertTrue(trip.good)
    }

    @Test
    fun aTripThatDidNotArriveIsNotGood() {
        val trip = trip("s-r-nagar", "hitec-city")
        trip.at("ameerpet")
        assertFalse(trip.good)
    }

    @Test
    fun anOffRouteAlertDuringTheTripIsNotGood() {
        val trip = trip("s-r-nagar", "hitec-city")
        trip.at("ameerpet")
        trip.at("begumpet")
        trip.path.drop(1).forEach { trip.at(it.id) }
        assertTrue(trip.arrived)
        assertFalse(trip.good)
    }

    @Test
    fun goingPastTheStopAfterArrivalIsNotGood() {
        val trip = trip("s-r-nagar", "ameerpet")
        trip.at("ameerpet")
        assertTrue(trip.good)
        trip.at("panjagutta")
        assertFalse(trip.good)
    }

    @Test
    fun askOnlyAfterTwoGoodTripsAndOnlyOnce() {
        assertFalse(ReviewRules.due(goodTrips = 0, asked = false))
        assertFalse(ReviewRules.due(goodTrips = 1, asked = false))
        assertTrue(ReviewRules.due(goodTrips = 2, asked = false))
        assertTrue(ReviewRules.due(goodTrips = 5, asked = false))
        assertFalse(ReviewRules.due(goodTrips = 2, asked = true))
    }
}
