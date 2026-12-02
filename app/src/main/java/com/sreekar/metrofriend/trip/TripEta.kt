package com.sreekar.metrofriend.trip

import com.sreekar.metrofriend.stations.MetroRoute
import kotlin.math.roundToLong

object TripEta {
    private const val SECONDS_PER_STOP = 49.0
    private const val METERS_PER_SECOND = 14.3
    private const val TRANSFER_SECONDS = 160.0

    fun remainingSeconds(route: MetroRoute, fromIndex: Int): Long {
        val path = route.path
        if (fromIndex >= path.lastIndex) return 0
        val ride = (fromIndex until path.lastIndex).sumOf { i ->
            val a = path[i]
            val b = path[i + 1]
            SECONDS_PER_STOP + a.distanceMetersTo(b.latitude, b.longitude) / METERS_PER_SECOND
        }
        val transfers = route.legs.dropLast(1)
            .runningFold(0) { sum, leg -> sum + leg.stops }
            .drop(1)
            .count { it >= fromIndex }
        return (ride + transfers * TRANSFER_SECONDS).roundToLong()
    }
}
