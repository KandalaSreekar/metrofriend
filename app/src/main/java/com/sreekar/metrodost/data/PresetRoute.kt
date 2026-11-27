package com.sreekar.metrodost.data

import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.min

data class PresetRoute(
    val id: String,
    val name: String,
    val fromStationId: String,
    val toStationId: String,
    val departure: LocalTime,
    val reminder: StopReminder? = null,
)

data class StopReminder(
    val stationId: String,
    val message: String,
    val phone: String? = null,
)

object PresetSuggestion {
    fun suggest(presets: List<PresetRoute>, stationId: String, now: LocalTime): PresetRoute? =
        presets
            .filter { it.fromStationId == stationId }
            .minByOrNull { minutesApart(it.departure, now) }

    private fun minutesApart(a: LocalTime, b: LocalTime): Int {
        val diff = abs(a.toSecondOfDay() - b.toSecondOfDay()) / 60
        return min(diff, 24 * 60 - diff)
    }
}
