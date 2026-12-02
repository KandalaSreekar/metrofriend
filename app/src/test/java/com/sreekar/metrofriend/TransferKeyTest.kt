package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.stations.transferKeys
import com.sreekar.metrofriend.trip.TripProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferKeyTest {
    @Test
    fun commuteToChaitanyapuriChangesFromBlueTowardsNagoleToRedTowardsLbNagar() {
        val route = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!
        val key = route.transferKeys.single()
        assertEquals(TransferKey("ameerpet", MetroLine.BLUE, "nagole", MetroLine.RED, "l-b-nagar"), key)
        assertEquals("ameerpet/BLUE-nagole/RED-l-b-nagar", key.id)
    }

    @Test
    fun commuteBackChangesFromRedTowardsMiyapurToBlueTowardsRaidurg() {
        val key = RoutePlanner.plan("chaitanyapuri", "durgam-cheruvu")!!.transferKeys.single()
        assertEquals(TransferKey("ameerpet", MetroLine.RED, "miyapur", MetroLine.BLUE, "raidurg"), key)
    }

    @Test
    fun idRoundTripsEvenWithDashesInStationIds() {
        val key = TransferKey("ameerpet", MetroLine.BLUE, "nagole", MetroLine.RED, "l-b-nagar")
        assertEquals(key, TransferKey.parse(key.id))
        assertNull(TransferKey.parse("ameerpet/PURPLE-x/RED-l-b-nagar"))
        assertNull(TransferKey.parse("nowhere/BLUE-nagole/RED-l-b-nagar"))
    }

    @Test
    fun transferAlertCarriesItsKeyAndDestinationAlertDoesNot() {
        val route = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!
        val alerts = TripProgress(route).alerts
        assertEquals(route.transferKeys.single(), alerts.first().transfer)
        assertNull(alerts.last().transfer)
        assertTrue(RoutePlanner.plan("miyapur", "ameerpet")!!.transferKeys.isEmpty())
    }
}
