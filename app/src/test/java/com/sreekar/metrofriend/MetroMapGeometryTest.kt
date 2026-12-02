package com.sreekar.metrofriend

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.ui.map.MapTransform
import com.sreekar.metrofriend.ui.map.MetroMapGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroMapGeometryTest {
    @Test
    fun northIsUpAndEastIsRight() {
        val miyapur = MetroMapGeometry.position(MetroStations.require("miyapur"))
        val lbNagar = MetroMapGeometry.position(MetroStations.require("l-b-nagar"))
        assertTrue(miyapur.x < lbNagar.x)
        assertTrue(miyapur.y < lbNagar.y)
    }

    @Test
    fun distancesAreInMeters() {
        val ameerpet = MetroStations.require("ameerpet")
        val panjagutta = MetroStations.require("panjagutta")
        val mapDistance = (MetroMapGeometry.position(ameerpet) - MetroMapGeometry.position(panjagutta)).getDistance()
        val realDistance = ameerpet.distanceMetersTo(panjagutta.latitude, panjagutta.longitude)
        assertEquals(realDistance, mapDistance.toDouble(), realDistance * 0.01)
    }

    @Test
    fun networkBoundsContainEveryStation() {
        val network = MetroMapGeometry.network
        MetroStations.all.forEach { assertTrue(it.name, network.contains(MetroMapGeometry.position(it))) }
    }

    @Test
    fun routeFocusContainsTheRouteAndIsSmallerThanTheNetwork() {
        val route = RoutePlanner.plan("durgam-cheruvu", "chaitanyapuri")!!
        val focus = MetroMapGeometry.focus(route, route.from, route.to)
        route.path.forEach { assertTrue(it.name, focus.contains(MetroMapGeometry.position(it))) }
        assertTrue(focus.width * focus.height < MetroMapGeometry.network.width * MetroMapGeometry.network.height)
    }

    @Test
    fun singleStationFocusIsCenteredOnIt() {
        val station = MetroStations.require("mg-bus-station")
        val focus = MetroMapGeometry.focus(null, station, null)
        assertEquals(0f, (MetroMapGeometry.position(station) - focus.center).getDistance(), 0.01f)
        assertEquals(8_000f, focus.width, 1f)
    }

    @Test
    fun trimStopsPartWayAlongASegment() {
        val points = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f))
        assertEquals(20f, MetroMapGeometry.length(points))
        assertEquals(listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 5f)), MetroMapGeometry.trim(points, 15f))
        assertEquals(points, MetroMapGeometry.trim(points, 30f))
        assertTrue(MetroMapGeometry.trim(points, 0f).isEmpty())
    }

    @Test
    fun transformFitsTheViewportAndCentersIt() {
        val transform = MapTransform(Rect(0f, 0f, 100f, 50f), Size(400f, 400f))
        assertEquals(4f, transform.scale)
        assertEquals(Offset(200f, 200f), transform.toScreen(Offset(50f, 25f)))
        assertEquals(Offset(0f, 100f), transform.toScreen(Offset(0f, 0f)))
    }
}
