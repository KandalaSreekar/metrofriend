package com.sreekar.metrofriend.trip

import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import kotlin.math.cos
import kotlin.math.hypot

data class RouteMatch(
    val startIndex: Int,
    val nextIndex: Int,
    val distanceMeters: Double,
    val alreadyAtDestination: Boolean,
)

object RoutePosition {
    const val MAX_ROUTE_DISTANCE_METERS = 1_000.0
    private const val METERS_PER_DEGREE_LAT = 111_320.0

    fun locate(
        route: MetroRoute,
        latitude: Double,
        longitude: Double,
        matchRadiusMeters: Double = TripProgress.MATCH_RADIUS_METERS,
        maxRouteDistanceMeters: Double = MAX_ROUTE_DISTANCE_METERS,
    ): RouteMatch? {
        val path = route.path
        if (path.size < 2) return null

        var bestSegment = 0
        var bestDistance = Double.POSITIVE_INFINITY
        for (i in 0 until path.lastIndex) {
            val dist = distanceToSegmentMeters(path[i], path[i + 1], latitude, longitude)
            if (dist < bestDistance) {
                bestDistance = dist
                bestSegment = i
            }
        }
        if (bestDistance > maxRouteDistanceMeters) return null

        val destDist = path.last().distanceMetersTo(latitude, longitude)
        if (destDist <= matchRadiusMeters) {
            val lastStart = path.lastIndex - 1
            return RouteMatch(
                startIndex = lastStart,
                nextIndex = path.lastIndex,
                distanceMeters = destDist,
                alreadyAtDestination = true,
            )
        }

        val nextStation = path[bestSegment + 1]
        val startIndex = if (
            bestSegment + 1 < path.lastIndex &&
            nextStation.distanceMetersTo(latitude, longitude) <= matchRadiusMeters
        ) {
            bestSegment + 1
        } else {
            bestSegment
        }
        return RouteMatch(
            startIndex = startIndex,
            nextIndex = startIndex + 1,
            distanceMeters = bestDistance,
            alreadyAtDestination = false,
        )
    }

    private fun distanceToSegmentMeters(
        a: MetroStation,
        b: MetroStation,
        latitude: Double,
        longitude: Double,
    ): Double {
        val cosLat = cos(Math.toRadians((a.latitude + b.latitude) * 0.5))
        val bx = (b.longitude - a.longitude) * METERS_PER_DEGREE_LAT * cosLat
        val by = (b.latitude - a.latitude) * METERS_PER_DEGREE_LAT
        val px = (longitude - a.longitude) * METERS_PER_DEGREE_LAT * cosLat
        val py = (latitude - a.latitude) * METERS_PER_DEGREE_LAT
        val lenSq = bx * bx + by * by
        val t = if (lenSq == 0.0) 0.0 else ((px * bx + py * by) / lenSq).coerceIn(0.0, 1.0)
        val cx = t * bx
        val cy = t * by
        return hypot(px - cx, py - cy)
    }
}
