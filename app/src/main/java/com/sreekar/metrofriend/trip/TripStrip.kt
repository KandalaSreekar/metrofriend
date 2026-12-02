package com.sreekar.metrofriend.trip

import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation

data class TripStrip(val legs: List<Leg>, val position: Int) {
    data class Leg(val line: MetroLine, val stops: Int)

    val total: Int get() = legs.sumOf { it.stops }

    val transfers: List<Int> get() = legs.dropLast(1).runningFold(0) { sum, leg -> sum + leg.stops }.drop(1)

    val currentLine: MetroLine get() {
        var end = 0
        legs.forEach { leg ->
            end += leg.stops
            if (position < end) return leg.line
        }
        return legs.last().line
    }

    companion object {
        fun of(route: MetroRoute, current: MetroStation): TripStrip = TripStrip(
            legs = route.legs.map { Leg(it.line, it.stops) },
            position = route.path.indexOf(current).coerceAtLeast(0),
        )
    }
}
