package com.sreekar.metrofriend.stations

import kotlin.math.min

object GeofenceRadius {
    const val MAX_METERS = 250.0
    const val NEIGHBOUR_SHARE = 0.45

    private val radii: Map<String, Double> = MetroStations.all.associate { station ->
        val nearest = MetroStations.all
            .filter { it.id != station.id }
            .minOf { station.distanceMetersTo(it.latitude, it.longitude) }
        station.id to min(MAX_METERS, NEIGHBOUR_SHARE * nearest)
    }

    fun of(station: MetroStation): Double = radii.getValue(station.id)

    val smallest: Double get() = radii.values.min()
}
