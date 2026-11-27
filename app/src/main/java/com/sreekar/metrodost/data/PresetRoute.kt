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
)

object PresetSuggestion {
    const val WINDOW_MINUTES = 180

    fun suggest(presets: List<PresetRoute>, stationId: String, now: LocalTime): PresetRoute? =
        presets
            .filter { it.fromStationId == stationId }
            .map { it to minutesApart(it.departure, now) }
            .filter { it.second <= WINDOW_MINUTES }
            .minByOrNull { it.second }
            ?.first

    private fun minutesApart(a: LocalTime, b: LocalTime): Int {
        val diff = abs(a.toSecondOfDay() - b.toSecondOfDay()) / 60
        return min(diff, 24 * 60 - diff)
    }
}
