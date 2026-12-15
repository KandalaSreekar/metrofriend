package com.sreekar.metrofriend.trip

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.sreekar.metrofriend.data.EventLog
import com.sreekar.metrofriend.data.StopReminder
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.RoutePlanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TripState(
    val route: MetroRoute,
    val current: MetroStation,
    val next: MetroStation?,
    val stopsLeft: Int,
    val arrivalAtMillis: Long,
)

class TripManager(context: Context, private val log: EventLog, private val words: TripWords = ResourceTripWords(context)) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("trip", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow<TripState?>(null)
    val state: StateFlow<TripState?> = _state.asStateFlow()

    var progress: TripProgress? = null
        private set

    val isActive: Boolean get() = progress != null

    fun start(route: MetroRoute, reminder: StopReminder? = null, startIndex: Int = 0) {
        val index = startIndex.coerceIn(0, (route.path.lastIndex - 1).coerceAtLeast(0))
        val trip = TripProgress(route, reminder, words = words, startIndex = index)
        val reminderStation = reminder?.stationId?.let { id ->
            trip.path.subList((index + 1).coerceAtMost(trip.path.lastIndex), trip.path.lastIndex).firstOrNull { it.id == id }
        }
        val stopsLeft = trip.path.lastIndex - index
        val summary = if (index == 0) {
            "Trip started: ${route.from.name} to ${route.to.name}, $stopsLeft stops."
        } else {
            val next = trip.path.getOrNull(index + 1)?.name ?: route.to.name
            "Trip joined on train: next stop $next to ${route.to.name}, $stopsLeft stops left."
        }
        log.add(
            "TRIP",
            summary + (reminderStation?.let { " Reminder at ${it.name}." } ?: ""),
        )
        prefs.edit {
            putString(KEY_FROM, route.from.id)
            putString(KEY_TO, route.to.id)
            putInt(KEY_START_INDEX, index)
            putString(KEY_REMINDER_STATION, reminder?.stationId)
            putString(KEY_REMINDER_MESSAGE, reminder?.message)
            putString(KEY_REMINDER_PHONE, reminder?.phone)
        }
        progress = trip
        _state.value = TripState(route, trip.path[index], trip.path.getOrNull(index + 1), stopsLeft, arrivalAt(route, index))
        ContextCompat.startForegroundService(appContext, Intent(appContext, TripService::class.java))
    }

    fun stop() {
        if (progress != null) log.add("TRIP", "Trip ended before the destination.")
        clear()
        appContext.stopService(Intent(appContext, TripService::class.java))
    }

    fun restore(): Boolean {
        if (progress != null) return true
        val from = prefs.getString(KEY_FROM, null) ?: return false
        val to = prefs.getString(KEY_TO, null) ?: return false
        val route = RoutePlanner.plan(from, to) ?: return false
        val station = prefs.getString(KEY_REMINDER_STATION, null)
        val message = prefs.getString(KEY_REMINDER_MESSAGE, null)
        val reminder = if (station != null && message != null) {
            StopReminder(station, message, prefs.getString(KEY_REMINDER_PHONE, null))
        } else {
            null
        }
        val startIndex = prefs.getInt(KEY_START_INDEX, 0)
        progress = TripProgress(route, reminder, words = words, startIndex = startIndex)
        return true
    }

    fun apply(events: List<TripEvent>) {
        val trip = progress ?: return
        events.forEach { event ->
            when (event) {
                is TripEvent.Progress -> {
                    prefs.edit { putInt(KEY_START_INDEX, event.index) }
                    _state.value =
                        TripState(trip.route, event.current, event.next, event.stopsLeft, arrivalAt(trip.route, event.index))
                }
                is TripEvent.Arrived -> clear()
                is TripEvent.Alert, is TripEvent.OffRoute -> Unit
            }
        }
    }

    private fun arrivalAt(route: MetroRoute, index: Int): Long =
        System.currentTimeMillis() + TripEta.remainingSeconds(route, index) * 1000

    private fun clear() {
        prefs.edit { clear() }
        progress = null
        _state.value = null
    }

    private companion object {
        const val KEY_FROM = "from"
        const val KEY_TO = "to"
        const val KEY_START_INDEX = "start_index"
        const val KEY_REMINDER_STATION = "reminder_station"
        const val KEY_REMINDER_MESSAGE = "reminder_message"
        const val KEY_REMINDER_PHONE = "reminder_phone"
    }
}
