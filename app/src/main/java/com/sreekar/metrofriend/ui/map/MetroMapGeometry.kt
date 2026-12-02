package com.sreekar.metrofriend.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

internal object MetroMapGeometry {
    private const val METERS_PER_DEGREE_LATITUDE = 110_574.0
    private const val METERS_PER_DEGREE_LONGITUDE_AT_EQUATOR = 111_320.0
    private const val NETWORK_MARGIN_METERS = 900f
    private const val ROUTE_MARGIN_METERS = 1_200f
    private const val STATION_SPAN_METERS = 8_000f

    private val originLatitude = MetroStations.all.map { it.latitude }.average()
    private val originLongitude = MetroStations.all.map { it.longitude }.average()
    private val longitudeScale = METERS_PER_DEGREE_LONGITUDE_AT_EQUATOR * cos(Math.toRadians(originLatitude))

    val lines: Map<MetroLine, List<MetroStation>> =
        MetroStations.lineOrder.mapValues { (_, ids) -> ids.map(MetroStations::require) }

    val terminals: Set<MetroStation> = lines.values.flatMap { listOf(it.first(), it.last()) }.toSet()

    val interchanges: Set<MetroStation> = MetroStations.all.filter { it.lines.size > 1 }.toSet()

    val network: Rect = bounds(MetroStations.all, NETWORK_MARGIN_METERS)

    fun position(station: MetroStation): Offset = Offset(
        ((station.longitude - originLongitude) * longitudeScale).toFloat(),
        ((originLatitude - station.latitude) * METERS_PER_DEGREE_LATITUDE).toFloat(),
    )

    fun bounds(stations: List<MetroStation>, marginMeters: Float, minSpanMeters: Float = 0f): Rect {
        val points = stations.map(::position)
        val left = points.minOf { it.x }
        val right = points.maxOf { it.x }
        val top = points.minOf { it.y }
        val bottom = points.maxOf { it.y }
        val halfWidth = max(right - left, minSpanMeters) / 2 + marginMeters
        val halfHeight = max(bottom - top, minSpanMeters) / 2 + marginMeters
        val center = Offset((left + right) / 2, (top + bottom) / 2)
        return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
    }

    fun focus(route: MetroRoute?, from: MetroStation?, to: MetroStation?): Rect = when {
        route != null -> bounds(route.path, ROUTE_MARGIN_METERS, STATION_SPAN_METERS)
        from != null && to != null -> bounds(listOf(from, to), ROUTE_MARGIN_METERS, STATION_SPAN_METERS)
        from != null -> bounds(listOf(from), 0f, STATION_SPAN_METERS)
        to != null -> bounds(listOf(to), 0f, STATION_SPAN_METERS)
        else -> network
    }

    fun length(points: List<Offset>): Float =
        points.zipWithNext { a, b -> (b - a).getDistance() }.sum()

    fun trim(points: List<Offset>, maxLength: Float): List<Offset> {
        if (points.isEmpty() || maxLength <= 0f) return emptyList()
        val result = mutableListOf(points.first())
        var remaining = maxLength
        for ((a, b) in points.zipWithNext()) {
            val segment = (b - a).getDistance()
            if (segment >= remaining) {
                if (segment > 0f) result += a + (b - a) * (remaining / segment)
                return result
            }
            result += b
            remaining -= segment
        }
        return result
    }
}

internal class MapTransform(viewport: Rect, size: Size) {
    val scale: Float = min(size.width / viewport.width, size.height / viewport.height)
    private val dx = size.width / 2 - viewport.center.x * scale
    private val dy = size.height / 2 - viewport.center.y * scale

    fun toScreen(point: Offset): Offset = Offset(point.x * scale + dx, point.y * scale + dy)
}
