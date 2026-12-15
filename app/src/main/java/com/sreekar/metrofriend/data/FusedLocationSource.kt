package com.sreekar.metrofriend.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await

class FusedLocationSource(context: Context) : LocationSource {
    private val appContext = context.applicationContext
    private val client = LocationServices.getFusedLocationProviderClient(appContext)

    @SuppressLint("MissingPermission")
    override suspend fun current(): Coordinates? = fetch(MAX_AGE_NANOS, Priority.PRIORITY_BALANCED_POWER_ACCURACY)

    @SuppressLint("MissingPermission")
    override suspend fun fresh(): Coordinates? = fetch(FRESH_AGE_NANOS, Priority.PRIORITY_HIGH_ACCURACY)

    @SuppressLint("MissingPermission")
    private suspend fun fetch(maxAgeNanos: Long, priority: Int): Coordinates? {
        val allowed = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED }
        if (!allowed) return null
        val location = runCatching {
            client.lastLocation.await()
                ?.takeIf { SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < maxAgeNanos }
                ?: client.getCurrentLocation(priority, CancellationTokenSource().token).await()
        }.getOrNull() ?: return null
        return Coordinates(location.latitude, location.longitude)
    }

    private companion object {
        const val MAX_AGE_NANOS = 5 * 60 * 1_000_000_000L
        const val FRESH_AGE_NANOS = 15 * 1_000_000_000L
    }
}
