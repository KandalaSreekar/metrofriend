package com.sreekar.metrodost.tracking

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.sreekar.metrodost.App
import com.sreekar.metrodost.stations.MetroHours
import com.sreekar.metrodost.stations.MetroStations
import java.time.Duration
import java.time.ZonedDateTime

object StationTracker {
    const val RADIUS_METERS = 150f
    private const val RESPONSIVENESS_MS = 60_000
    private const val ALARM_WINDOW_MS = 5 * 60_000L
    private const val TAG = "StationTracker"

    fun sync(context: Context, now: ZonedDateTime = ZonedDateTime.now(MetroHours.ZONE)) {
        val app = context.applicationContext
        val nextChange = MetroHours.nextChange(now)
        scheduleNextChange(app, nextChange)
        if (TrackingPermissions.canTrack(app) && MetroHours.isOpen(now)) {
            addGeofences(app, Duration.between(now, nextChange).toMillis())
        } else {
            removeGeofences(app)
            (app as? App)?.stationBubble?.hideAll()
        }
    }

    @SuppressLint("MissingPermission")
    private fun addGeofences(context: Context, durationMs: Long) {
        if (!TrackingPermissions.canTrack(context)) return
        val geofences = MetroStations.all.map { station ->
            Geofence.Builder()
                .setRequestId(station.id)
                .setCircularRegion(station.latitude, station.longitude, RADIUS_METERS)
                .setExpirationDuration(durationMs)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                .setNotificationResponsiveness(RESPONSIVENESS_MS)
                .build()
        }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()
        LocationServices.getGeofencingClient(context)
            .addGeofences(request, geofencePendingIntent(context))
            .addOnFailureListener { Log.w(TAG, "Could not add station geofences", it) }
    }

    private fun removeGeofences(context: Context) {
        LocationServices.getGeofencingClient(context).removeGeofences(geofencePendingIntent(context))
    }

    private fun scheduleNextChange(context: Context, at: ZonedDateTime) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, TrackingReceiver::class.java).setAction(TrackingReceiver.ACTION_METRO_HOURS)
        val pending = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.setWindow(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), ALARM_WINDOW_MS, pending)
    }

    private fun geofencePendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, GeofenceReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
}
