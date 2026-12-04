package com.sreekar.metrofriend.trip

import android.content.Context
import com.sreekar.metrofriend.data.LanguageRepository
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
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
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.tracking.TrackingPermissions
import java.util.Date
import kotlin.math.roundToInt

class TripService : Service() {
    private val app: App get() = application as App
    private val locationClient by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private var tracking = false
    private var pendingAlert: TripAlert? = null
    private var offRoute: TripEvent.OffRoute? = null
    private var startedTrip: TripProgress? = null
    private var watching: TripProgress? = null
    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private var counted: TripProgress? = null
    private val endWatch = Runnable {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, watchNotification())
        countIfGood()
        stopSelf()
    }

    private fun countIfGood() {
        val trip = watching?.takeIf { it.good && it !== counted } ?: return
        counted = trip
        app.reviewPrompt.recordGoodTrip()
        app.eventLog.add("REVIEW", "Good trip ${app.reviewPrompt.goodTrips}: no off-route alert during the trip or in the 2 minutes after.")
    }

    private val callback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val trip = app.tripManager.progress ?: watching ?: return
            result.locations.forEach { dispatch(trip.onLocation(it.latitude, it.longitude), it.accuracy) }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageRepository.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_END -> {
                app.tripManager.stop()
                return START_NOT_STICKY
            }
            ACTION_NEW_ROUTE -> {
                startNewRoute(intent.getStringExtra(EXTRA_STATION_ID), intent.getStringExtra(EXTRA_DESTINATION_ID))
                if (!app.tripManager.isActive && watching == null) stopSelf()
                return START_NOT_STICKY
            }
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
        val trip = manager.progress
        if (trip != null && trip !== startedTrip) {
            startedTrip = trip
            countIfGood()
            watching = null
            pendingAlert = null
            offRoute = null
            handler.removeCallbacks(endWatch)
            app.stationBubble.hideAll()
            app.tripAlerter.prepare(trip.alerts.map { it.message })
            dispatch(trip.start())
        }
        if (!tracking) {
            tracking = true
            requestUpdates()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        countIfGood()
        handler.removeCallbacks(endWatch)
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
        val trip = app.tripManager.progress ?: watching
        val stops = trip?.path?.lastIndex
        app.tripManager.apply(events)
        val notifications = getSystemService(NotificationManager::class.java)
        if (events.any { it is TripEvent.Progress }) {
            pendingAlert = null
            offRoute = null
        }
        events.forEach { event ->
            when (event) {
                is TripEvent.Alert -> {
                    app.eventLog.add("TRIP", "Alert: ${event.alert.message}")
                    app.tripAlerter.alert(event.alert)
                    pendingAlert = event.alert
                }
                is TripEvent.OffRoute -> {
                    app.eventLog.add("TRIP", "Off route at ${event.station.name}$gps.")
                    app.tripAlerter.alert(
                        event.alert,
                        onNewRoute = { startNewRoute(event.station.id, event.destination.id) },
                        onChangeDestination = { changeDestination(event.station) },
                    )
                    pendingAlert = event.alert
                    offRoute = event
                }
                is TripEvent.Arrived -> {
                    app.eventLog.add("STATION", "At ${event.destination.name}, stop $stops of $stops${missedText(event.missed)}$gps.")
                    app.eventLog.add("TRIP", "Arrived at ${event.destination.name}. Trip ended.")
                    app.stationBubble.quietAfterArrival(event.destination.id)
                    watching = trip
                    pendingAlert = null
                    offRoute = null
                    notifications.notify(NOTIFICATION_ID, watchNotification())
                    handler.postDelayed(endWatch, WATCH_AFTER_ARRIVAL_MS)
                    return
                }
                is TripEvent.Progress ->
                    app.eventLog.add("STATION", "At ${event.current.name}, stop ${event.index} of $stops${missedText(event.missed)}$gps.")
            }
        }
        notifications.notify(NOTIFICATION_ID, if (watching != null) watchNotification() else progressNotification())
    }

    private fun watchNotification(): Notification {
        val alert = pendingAlert
        if (alert != null) return alertNotification(alert.title, alert.detail, offRoute)
        val destination = watching?.route?.to?.name.orEmpty()
        return alertNotification(getString(R.string.trip_arrived_title, destination), getString(R.string.trip_arrived_body))
    }

    private fun startNewRoute(fromId: String?, toId: String?) {
        val route = RoutePlanner.plan(fromId ?: return, toId ?: return) ?: return
        app.eventLog.add("TRIP", "New route tapped at ${route.from.name}.")
        app.tripManager.start(route, (app.tripManager.progress ?: watching)?.reminder)
    }

    private fun changeDestination(station: MetroStation) {
        app.eventLog.add("TRIP", "Change destination tapped at ${station.name}.")
        startActivity(changeDestinationIntent(station))
    }

    private fun changeDestinationIntent(station: MetroStation): Intent =
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .setAction(MainActivity.ACTION_WHERE_TO)
            .putExtra(MainActivity.EXTRA_STATION_ID, station.id)
            .putExtra(MainActivity.EXTRA_END_TRIP, true)

    private fun NotificationCompat.Builder.addOffRoute(event: TripEvent.OffRoute?): NotificationCompat.Builder {
        if (event == null) return this
        setSmallIcon(R.drawable.ic_warning)
        setColor(getColor(R.color.off_route))
        val newRoute = Intent(this@TripService, TripService::class.java)
            .setAction(ACTION_NEW_ROUTE)
            .putExtra(EXTRA_STATION_ID, event.station.id)
            .putExtra(EXTRA_DESTINATION_ID, event.destination.id)
        return addAction(
            0,
            getString(R.string.trip_new_route),
            PendingIntent.getService(this@TripService, 2, newRoute, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
        ).addAction(
            0,
            getString(R.string.trip_change_destination),
            PendingIntent.getActivity(
                this@TripService,
                3,
                changeDestinationIntent(event.station),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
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
            .addOffRoute(offRoute)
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

    private fun alertNotification(title: String, text: String, offRoute: TripEvent.OffRoute? = null): Notification =
        NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_metro)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .addOffRoute(offRoute)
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
        private const val ACTION_NEW_ROUTE = "com.sreekar.metrofriend.action.NEW_ROUTE"
        private const val EXTRA_STATION_ID = "com.sreekar.metrofriend.extra.STATION_ID"
        private const val EXTRA_DESTINATION_ID = "com.sreekar.metrofriend.extra.DESTINATION_ID"
        private const val WATCH_AFTER_ARRIVAL_MS = 120_000L
        private const val CHANNEL_PROGRESS = "trip_progress"
        private const val CHANNEL_ALERTS = "trip_alerts"
        private const val NOTIFICATION_ID = 10
        private const val UPDATE_INTERVAL_MS = 5_000L
        private const val MIN_UPDATE_INTERVAL_MS = 2_000L
        private const val STRIP_SIDE_MARGIN_DP = 96
        private const val STRIP_HEIGHT_DP = 22
    }
}
