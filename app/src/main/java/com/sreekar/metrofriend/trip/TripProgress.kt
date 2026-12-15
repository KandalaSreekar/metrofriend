package com.sreekar.metrofriend.trip

import com.sreekar.metrofriend.data.StopReminder
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.nearestWithin
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.stations.transferAfter

data class TripAlert(
    val alertAtIndex: Int,
    val station: MetroStation,
    val detail: String,
    val transfer: TransferKey? = null,
    val call: String? = null,
    val atStation: Boolean = false,
    val title: String,
) {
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
    data class OffRoute(val alert: TripAlert, val destination: MetroStation) : TripEvent {
        val station: MetroStation get() = alert.station
    }
}

class TripProgress(
    val route: MetroRoute,
    val reminder: StopReminder? = null,
    private val matchRadiusMeters: Double = MATCH_RADIUS_METERS,
    private val words: TripWords = TripWords.English,
    startIndex: Int = 0,
) {
    val path: List<MetroStation> = route.path
    private val initialIndex: Int = startIndex.coerceIn(0, (path.lastIndex - 1).coerceAtLeast(0))
    val alerts: List<TripAlert> = buildAlerts()
    private val fired = mutableSetOf<Int>()
    var reachedIndex: Int = initialIndex
        private set
    var arrived: Boolean = false
        private set
    val good: Boolean get() = arrived && offRouteAlerts == 0
    private var offRouteAt: String? = null
    private var offRouteAlerts = 0

    init {
        alerts.forEachIndexed { i, alert ->
            val dueAt = if (alert.atStation) alert.alertAtIndex else alert.alertAtIndex + 1
            if (initialIndex >= dueAt) fired += i
        }
    }

    fun onLocation(latitude: Double, longitude: Double): List<TripEvent> {
        offRoute(latitude, longitude)?.let { return listOf(it) }
        if (arrived) return emptyList()
        val match = path.withIndex()
            .filter { it.index >= reachedIndex }
            .map { it to it.value.distanceMetersTo(latitude, longitude) }
            .filter { it.second <= matchRadiusMeters }
            .minByOrNull { it.second }
            ?.first
        val events = match?.let { advanceTo(it.index) }.orEmpty()
        if (arrived) return events
        return events + approachAlerts(latitude, longitude)
    }

    private fun offRoute(latitude: Double, longitude: Double): TripEvent? {
        if (offRouteAlerts >= MAX_OFF_ROUTE_ALERTS) return null
        val station = MetroStations.all.nearestWithin(latitude, longitude, matchRadiusMeters) ?: return null
        val ahead = path.drop(reachedIndex)
        if (station.id == offRouteAt || ahead.any { it.id == station.id }) return null
        if (ahead.any { it.distanceMetersTo(latitude, longitude) <= matchRadiusMeters }) return null
        offRouteAt = station.id
        offRouteAlerts++
        val alert = TripAlert(
            alertAtIndex = reachedIndex,
            station = station,
            detail = words.offRouteDetail(station.name, path[reachedIndex].name),
            title = words.offRouteTitle(),
        )
        return TripEvent.OffRoute(alert, path.last())
    }

    private fun approachAlerts(latitude: Double, longitude: Double): List<TripEvent> {
        val events = mutableListOf<TripEvent>()
        alerts.forEachIndexed { i, alert ->
            if (i in fired || alert.atStation) return@forEachIndexed
            if (reachedIndex !in alert.alertAtIndex - 1..alert.alertAtIndex) return@forEachIndexed
            val from = path[alert.alertAtIndex]
            val to = path[alert.alertAtIndex + 1]
            val previous = from.distanceMetersTo(latitude, longitude)
            val target = to.distanceMetersTo(latitude, longitude)
            val departed = reachedIndex == alert.alertAtIndex &&
                alert.alertAtIndex > 0 &&
                previous >= DEPARTURE_METERS &&
                target < from.distanceMetersTo(to.latitude, to.longitude)
            if (target > previous && !departed) return@forEachIndexed
            fired += i
            events += TripEvent.Alert(alert)
        }
        return events
    }

    fun start(): List<TripEvent> = advanceTo(initialIndex, force = true)

    private fun advanceTo(index: Int, force: Boolean = false): List<TripEvent> {
        if (index <= reachedIndex && !force) return emptyList()
        val missed = if (force) 0 else index - reachedIndex - 1
        reachedIndex = index
        val events = mutableListOf<TripEvent>()
        alerts.forEachIndexed { i, alert ->
            val dueAt = if (alert.atStation) alert.alertAtIndex else alert.alertAtIndex + 1
            if (i in fired || reachedIndex < dueAt) return@forEachIndexed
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
        val legAlerts = buildLegAlerts()
        val stop = reminderAlert() ?: return legAlerts
        return (legAlerts + stop).sortedBy { it.alertAtIndex }
    }

    private fun reminderAlert(): TripAlert? {
        val stop = reminder ?: return null
        val text = stop.message.trim()
        if (text.isEmpty()) return null
        val index = path.indices.firstOrNull { it in 1 until path.lastIndex && path[it].id == stop.stationId } ?: return null
        return TripAlert(
            alertAtIndex = index,
            station = path[index],
            detail = words.sentence(text),
            title = words.atStation(path[index].name),
            call = stop.phone?.trim()?.ifEmpty { null },
            atStation = true,
        )
    }

    private fun buildLegAlerts(): List<TripAlert> {
        var offset = 0
        return route.legs.mapIndexed { i, leg ->
            val endIndex = offset + leg.stops
            offset = endIndex
            val target = leg.to
            val detail = if (i == route.legs.lastIndex) {
                words.yourStop()
            } else {
                val nextLeg = route.legs[i + 1]
                words.changeTo(nextLeg.line, nextLeg.towards.name)
            }
            TripAlert(
                alertAtIndex = endIndex - 1,
                station = target,
                detail = detail,
                transfer = route.transferAfter(i),
                title = words.nextStation(target.name),
            )
        }
    }

    companion object {
        const val MATCH_RADIUS_METERS = 250.0
        const val DEPARTURE_METERS = 200.0
        const val MAX_OFF_ROUTE_ALERTS = 2
    }
}
