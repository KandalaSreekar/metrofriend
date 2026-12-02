package com.sreekar.metrofriend.data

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
    fun suggest(presets: List<PresetRoute>, stationId: String): PresetRoute? =
        presets.firstOrNull { it.fromStationId == stationId }
}
