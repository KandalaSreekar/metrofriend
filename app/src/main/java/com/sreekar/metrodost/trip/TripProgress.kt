package com.sreekar.metrodost.trip

import com.sreekar.metrodost.stations.MetroRoute
import com.sreekar.metrodost.stations.MetroStation
import com.sreekar.metrodost.stations.TransferKey
import com.sreekar.metrodost.stations.transferAfter

data class TripAlert(
    val alertAtIndex: Int,
    val station: MetroStation,
    val detail: String,
    val transfer: TransferKey? = null,
) {
    val title: String get() = "Next station: ${station.name}"
    val message: String get() = "$title. $detail"
}

sealed interface TripEvent {
    data class Progress(
        val current: MetroStation,
        val next: MetroStation?,
        val stopsLeft: Int,
        val index: Int,
        val missed: Int,
    ) : TripEvent
    data class Alert(val alert: TripAlert) : TripEvent
    data class Arrived(val destination: MetroStation, val missed: Int) : TripEvent
}

class TripProgress(val route: MetroRoute, private val matchRadiusMeters: Double = MATCH_RADIUS_METERS) {
    val path: List<MetroStation> = route.path
    val alerts: List<TripAlert> = buildAlerts()
    private val fired = mutableSetOf<Int>()
    var reachedIndex: Int = 0
        private set
    var arrived: Boolean = false
        private set

    fun onLocation(latitude: Double, longitude: Double): List<TripEvent> {
        if (arrived) return emptyList()
        val match = path.withIndex()
            .filter { it.index >= reachedIndex }
            .map { it to it.value.distanceMetersTo(latitude, longitude) }
            .filter { it.second <= matchRadiusMeters }
            .minByOrNull { it.second }
            ?.first
            ?: return emptyList()
        return advanceTo(match.index)
    }

    fun start(): List<TripEvent> = advanceTo(0, force = true)

    private fun advanceTo(index: Int, force: Boolean = false): List<TripEvent> {
        if (index <= reachedIndex && !force) return emptyList()
        val missed = if (force) 0 else index - reachedIndex - 1
        reachedIndex = index
        val events = mutableListOf<TripEvent>()
        alerts.forEachIndexed { i, alert ->
            if (i in fired || alert.alertAtIndex > reachedIndex) return@forEachIndexed
            fired += i
            if (reachedIndex <= alert.alertAtIndex + 1 && reachedIndex < path.lastIndex) {
                events += TripEvent.Alert(alert)
            }
        }
        if (reachedIndex == path.lastIndex) {
            arrived = true
            events += TripEvent.Arrived(path.last(), missed)
        } else {
            events += TripEvent.Progress(path[reachedIndex], path[reachedIndex + 1], path.lastIndex - reachedIndex, reachedIndex, missed)
        }
        return events
    }

    private fun buildAlerts(): List<TripAlert> {
        var offset = 0
        return route.legs.mapIndexed { i, leg ->
            val endIndex = offset + leg.stops
            offset = endIndex
            val target = leg.to
            val detail = if (i == route.legs.lastIndex) {
                "This is your stop."
            } else {
                val nextLeg = route.legs[i + 1]
                "Change to the ${nextLeg.line.displayName} towards ${nextLeg.towards.name}."
            }
            TripAlert(alertAtIndex = endIndex - 1, station = target, detail = detail, transfer = route.transferAfter(i))
        }
    }

    companion object { const val MATCH_RADIUS_METERS = 250.0 }
}
