package com.sreekar.metrofriend.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.sreekar.metrofriend.App
import com.sreekar.metrofriend.stations.GeofenceRadius
import com.sreekar.metrofriend.stations.MetroHours
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.nearestTo
import java.time.ZonedDateTime
import kotlin.math.roundToInt

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? App ?: return
        val log = app.eventLog
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            log.add("ERROR", "Station check failed: ${StationTracker.describe(event.errorCode)}")
            return
        }
        val stations = event.triggeringGeofences.orEmpty().mapNotNull { MetroStations.byId(it.requestId) }
        val location = event.triggeringLocation
        val where = location?.let { "GPS accuracy ${it.accuracy.roundToInt()} m" } ?: "no GPS fix"
        val names = if (stations.size > MAX_NAMED) {
            "${stations.size} stations"
        } else {
            stations.joinToString { "${it.name} (${GeofenceRadius.of(it).roundToInt()} m circle)" }
        }
        when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                if (!MetroHours.isOpen(ZonedDateTime.now(MetroHours.ZONE))) {
                    log.add("ENTER", "Near $names, $where. Metro is closed, so no bubble.")
                    return
                }
                log.add("ENTER", "Near $names, $where.")
                val station = location?.let { stations.nearestTo(it.latitude, it.longitude) } ?: stations.firstOrNull()
                station?.let(app.stationBubble::show)
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                log.add("EXIT", "Left $names, $where.")
                stations.forEach { app.stationBubble.leave(it.id) }
            }
        }
    }

    private companion object { const val MAX_NAMED = 3 }
}
