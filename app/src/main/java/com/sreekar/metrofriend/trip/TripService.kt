package com.sreekar.metrofriend.trip

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.text.format.DateFormat
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.sreekar.metrofriend.App
import com.sreekar.metrofriend.MainActivity
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.tracking.TrackingPermissions
import java.util.Date
import kotlin.math.roundToInt

class TripService : Service() {
    private val app: App get() = application as App
    private val locationClient by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private var tracking = false
    private var pendingAlert: TripAlert? = null

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val trip = app.tripManager.progress ?: return
            result.locations.forEach { dispatch(trip.onLocation(it.latitude, it.longitude), it.accuracy) }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_END) {
            app.tripManager.stop()
            return START_NOT_STICKY
        }
        val manager = app.tripManager
        if (!manager.restore() || !TrackingPermissions.hasLocation(this)) {
            manager.stop()
            stopSelf()
            return START_NOT_STICKY
        }
        getSystemService(NotificationManager::class.java).cancelAll()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            progressNotification(),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0,
        )
        if (!tracking) {
            tracking = true
            app.stationBubble.hideAll()
            manager.progress?.let { trip ->
                app.tripAlerter.prepare(trip.alerts.map { it.message })
                dispatch(trip.start())
            }
            requestUpdates()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        locationClient.removeLocationUpdates(callback)
        tracking = false
        super.onDestroy()
    }

    @SuppressLint("MissingPermission")
    private fun requestUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MS)
            .setMinUpdateIntervalMillis(MIN_UPDATE_INTERVAL_MS)
            .build()
        locationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    private fun dispatch(events: List<TripEvent>, accuracy: Float? = null) {
        if (events.isEmpty()) return
        val gps = accuracy?.let { ", GPS accuracy ${it.roundToInt()} m" }.orEmpty()
        val stops = app.tripManager.progress?.path?.lastIndex
        app.tripManager.apply(events)
        val notifications = getSystemService(NotificationManager::class.java)
        if (events.any { it is TripEvent.Progress }) pendingAlert = null
        events.forEach { event ->
            when (event) {
                is TripEvent.Alert -> {
                    app.eventLog.add("TRIP", "Alert: ${event.alert.message}")
                    app.tripAlerter.alert(event.alert)
                    pendingAlert = event.alert
                }
                is TripEvent.Arrived -> {
                    app.eventLog.add("STATION", "At ${event.destination.name}, stop $stops of $stops${missedText(event.missed)}$gps.")
                    app.eventLog.add("TRIP", "Arrived at ${event.destination.name}. Trip ended.")
                    app.stationBubble.quietAfterArrival(event.destination.id)
                    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    notifications.notify(
                        NOTIFICATION_ID,
                        arrivedNotification(getString(R.string.trip_arrived_title, event.destination.name), getString(R.string.trip_arrived_body)),
                    )
                    stopSelf()
                    return
                }
                is TripEvent.Progress ->
                    app.eventLog.add("STATION", "At ${event.current.name}, stop ${event.index} of $stops${missedText(event.missed)}$gps.")
            }
        }
        notifications.notify(NOTIFICATION_ID, progressNotification())
    }

    private fun missedText(missed: Int): String = when {
        missed <= 0 -> ""
        missed == 1 -> ", 1 station before it had no GPS fix"
        else -> ", $missed stations before it had no GPS fix"
    }

    private fun progressNotification(): Notification {
        val state = app.tripManager.state.value
        val title = state?.let { getString(R.string.trip_notification_title, it.route.to.name) } ?: getString(R.string.trip_notification_starting)
        val next = state?.let { it.next?.name ?: it.route.to.name }
        val arrival = state?.let { DateFormat.getTimeFormat(this).format(Date(it.arrivalAtMillis)) }
        val alert = pendingAlert
        val text = when {
            state == null -> null
            alert != null -> alert.message
            else -> getString(R.string.trip_notification_next, next, arrival)
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_metro)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(openAppIntent())
            .addAction(0, getString(R.string.trip_end), endIntent())
        if (state != null) {
            val strip = TripStrip.of(state.route, state.current)
            builder.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(stripView(R.layout.notification_trip, strip, state, text, arrival))
                .setCustomBigContentView(
                    stripView(
                        R.layout.notification_trip_expanded,
                        strip,
                        state,
                        alert?.message ?: resources.getQuantityString(R.plurals.trip_notification_text, state.stopsLeft, next, state.stopsLeft),
                        arrival,
                        title,
                    ),
                )
        }
        return builder.build()
    }

    private fun stripView(
        layout: Int,
        strip: TripStrip,
        state: TripState,
        text: String?,
        arrival: String?,
        title: String? = null,
    ): RemoteViews {
        val metrics = resources.displayMetrics
        val viewWidth = metrics.widthPixels - STRIP_SIDE_MARGIN_DP * metrics.density
        val bitmap = TripStripRenderer.render(
            this,
            strip,
            widthPx = metrics.widthPixels,
            heightPx = (STRIP_HEIGHT_DP * metrics.density * metrics.widthPixels / viewWidth).toInt(),
        )
        return RemoteViews(packageName, layout).apply {
            setImageViewBitmap(R.id.trip_strip, bitmap)
            setTextViewText(R.id.trip_next, text)
            if (layout == R.layout.notification_trip_expanded) {
                setTextViewText(R.id.trip_title, title)
                setTextViewText(R.id.trip_from, state.route.from.name)
                setTextViewText(R.id.trip_to, getString(R.string.trip_notification_arrive, arrival))
            }
        }
    }

    private fun arrivedNotification(title: String, text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_metro)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .build()

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun endIntent(): PendingIntent = PendingIntent.getService(
        this,
        1,
        Intent(this, TripService::class.java).setAction(ACTION_END),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_PROGRESS, getString(R.string.channel_trip_progress), NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, getString(R.string.channel_trip_alerts), NotificationManager.IMPORTANCE_HIGH)
                .apply { setSound(null, null) },
        )
    }

    companion object {
        const val ACTION_END = "com.sreekar.metrofriend.action.END_TRIP"
        private const val CHANNEL_PROGRESS = "trip_progress"
        private const val CHANNEL_ALERTS = "trip_alerts"
        private const val NOTIFICATION_ID = 10
        private const val UPDATE_INTERVAL_MS = 5_000L
        private const val MIN_UPDATE_INTERVAL_MS = 2_000L
        private const val STRIP_SIDE_MARGIN_DP = 96
        private const val STRIP_HEIGHT_DP = 22
    }
}
