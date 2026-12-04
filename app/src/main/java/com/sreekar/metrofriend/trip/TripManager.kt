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

    fun start(route: MetroRoute, reminder: StopReminder? = null) {
        val trip = TripProgress(route, reminder, words = words)
        val reminderStation = reminder?.stationId?.let { id -> trip.path.drop(1).dropLast(1).firstOrNull { it.id == id } }
        log.add(
            "TRIP",
            "Trip started: ${route.from.name} to ${route.to.name}, ${route.stops} stops." +
                (reminderStation?.let { " Reminder at ${it.name}." } ?: ""),
        )
        prefs.edit {
            putString(KEY_FROM, route.from.id)
            putString(KEY_TO, route.to.id)
            putString(KEY_REMINDER_STATION, reminder?.stationId)
            putString(KEY_REMINDER_MESSAGE, reminder?.message)
            putString(KEY_REMINDER_PHONE, reminder?.phone)
        }
        progress = trip
        _state.value = TripState(route, route.from, trip.path.getOrNull(1), route.stops, arrivalAt(route, 0))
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
        progress = TripProgress(route, reminder, words = words)
        return true
    }

    fun apply(events: List<TripEvent>) {
        val trip = progress ?: return
        events.forEach { event ->
            when (event) {
                is TripEvent.Progress -> _state.value =
                    TripState(trip.route, event.current, event.next, event.stopsLeft, arrivalAt(trip.route, event.index))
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
        const val KEY_REMINDER_STATION = "reminder_station"
        const val KEY_REMINDER_MESSAGE = "reminder_message"
        const val KEY_REMINDER_PHONE = "reminder_phone"
    }
}
