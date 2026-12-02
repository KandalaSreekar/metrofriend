package com.sreekar.metrofriend.tracking

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.sreekar.metrofriend.App
import com.sreekar.metrofriend.data.EventLog
import com.sreekar.metrofriend.stations.GeofenceRadius
import com.sreekar.metrofriend.stations.MetroHours
import com.sreekar.metrofriend.stations.MetroStations
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object StationTracker {
    private const val RESPONSIVENESS_MS = 30_000
    private const val ALARM_WINDOW_MS = 5 * 60_000L
    private val TIME = DateTimeFormatter.ofPattern("HH:mm")

    fun sync(context: Context, reason: String, now: ZonedDateTime = ZonedDateTime.now(MetroHours.ZONE)) {
        val app = context.applicationContext
        val log = (app as? App)?.eventLog
        val nextChange = MetroHours.nextChange(now)
        scheduleNextChange(app, nextChange)
        when {
            !TrackingPermissions.canTrack(app) -> stop(app, log, "$reason: location permission is off")
            !MetroHours.isOpen(now) -> stop(app, log, "$reason: metro is closed until ${TIME.format(nextChange)}")
            else -> addGeofences(app, Duration.between(now, nextChange).toMillis(), "$reason: watching", nextChange, log)
        }
    }

    private fun stop(context: Context, log: EventLog?, why: String) {
        removeGeofences(context)
        (context as? App)?.stationBubble?.hideAll()
        log?.add("WATCH", "Not watching stations ($why)")
    }

    @SuppressLint("MissingPermission")
    private fun addGeofences(context: Context, durationMs: Long, what: String, until: ZonedDateTime, log: EventLog?) {
        val geofences = MetroStations.all.map { station ->
            Geofence.Builder()
                .setRequestId(station.id)
                .setCircularRegion(station.latitude, station.longitude, GeofenceRadius.of(station).toFloat())
                .setExpirationDuration(durationMs)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                .setNotificationResponsiveness(RESPONSIVENESS_MS)
                .build()
        }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()
        val battery = if (TrackingPermissions.ignoresBatteryOptimizations(context)) "unrestricted" else "LIMITED"
        LocationServices.getGeofencingClient(context)
            .addGeofences(request, geofencePendingIntent(context))
            .addOnSuccessListener {
                log?.add("WATCH", "$what ${geofences.size} stations until ${TIME.format(until)}. Battery use: $battery.")
            }
            .addOnFailureListener { error ->
                val code = (error as? ApiException)?.statusCode
                log?.add("ERROR", "Could not watch stations: ${describe(code, error)}")
            }
    }

    fun describe(code: Int?, error: Throwable? = null): String = when (code) {
        GeofenceStatusCodes.GEOFENCE_NOT_AVAILABLE -> "location is off, or Google Location Accuracy is off"
        GeofenceStatusCodes.GEOFENCE_TOO_MANY_GEOFENCES -> "too many geofences"
        GeofenceStatusCodes.GEOFENCE_INSUFFICIENT_LOCATION_PERMISSION -> "location permission is not 'Allow all the time'"
        GeofenceStatusCodes.GEOFENCE_REQUEST_TOO_FREQUENT -> "too many requests, try later"
        null -> error?.message ?: "unknown error"
        else -> GeofenceStatusCodes.getStatusCodeString(code)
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
