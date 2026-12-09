package com.sreekar.metrofriend

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.ui.onboarding.OnboardingSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class OnboardingSampleTest {
    @Test
    fun sampleRouteChangesFromRedToBlueAtAmeerpet() {
        val route = OnboardingSample.route()
        assertEquals(listOf(MetroLine.RED, MetroLine.BLUE), route.legs.map { it.line })
        assertEquals("ameerpet", route.legs[1].from.id)
    }

    @Test
    fun bubbleStationExists() {
        assertNotNull(MetroStations.byId(OnboardingSample.BUBBLE_STATION_ID))
    }
}
