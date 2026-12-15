package com.sreekar.metrofriend.data

import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner

data class PresetRoute(
    val id: String,
    val name: String,
    val fromStationId: String,
    val toStationId: String,
    val reminder: StopReminder? = null,
)

data class StopReminder(
    val stationId: String,
    val message: String,
    val phone: String? = null,
)

object PresetSuggestion {
    const val MIN_DISTANCE_METERS = 2_500.0

    fun suggest(presets: List<PresetRoute>, stationId: String): PresetRoute? {
        val current = MetroStations.byId(stationId) ?: return null
        val eligible = presets.mapNotNull { preset ->
            if (preset.toStationId == stationId) return@mapNotNull null
            val destination = MetroStations.byId(preset.toStationId) ?: return@mapNotNull null
            val distance = current.distanceMetersTo(destination.latitude, destination.longitude)
            if (distance < MIN_DISTANCE_METERS) return@mapNotNull null
            if (RoutePlanner.plan(stationId, preset.toStationId) == null) return@mapNotNull null
            preset to distance
        }
        if (eligible.isEmpty()) return null
        eligible.firstOrNull { it.first.fromStationId == stationId }?.let { return it.first }
        return eligible.maxByOrNull { it.second }?.first
    }
}
