package com.sreekar.metrodost.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.sreekar.metrodost.App
import com.sreekar.metrodost.stations.MetroHours
import com.sreekar.metrodost.stations.MetroStations
import com.sreekar.metrodost.stations.nearestTo
import java.time.ZonedDateTime

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        val bubble = (context.applicationContext as? App)?.stationBubble ?: return
        val stations = event.triggeringGeofences.orEmpty().mapNotNull { MetroStations.byId(it.requestId) }
        when (event.geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                if (!MetroHours.isOpen(ZonedDateTime.now(MetroHours.ZONE))) return
                val location = event.triggeringLocation
                val station = location?.let { stations.nearestTo(it.latitude, it.longitude) } ?: stations.firstOrNull()
                station?.let(bubble::show)
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> stations.forEach { bubble.leave(it.id) }
        }
    }
}
