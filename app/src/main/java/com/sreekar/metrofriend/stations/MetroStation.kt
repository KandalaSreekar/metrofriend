package com.sreekar.metrofriend.stations

import androidx.annotation.StringRes
import com.sreekar.metrofriend.R
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class MetroLine(val displayName: String, val color: Long, @StringRes val nameRes: Int) {
    RED("Red Line", 0xFFE53935, R.string.line_red),
    BLUE("Blue Line", 0xFF1E88E5, R.string.line_blue),
    GREEN("Green Line", 0xFF43A047, R.string.line_green),
}

data class MetroStation(
    val id: String,
    val name: String,
    val lines: List<MetroLine>,
    val latitude: Double,
    val longitude: Double,
) {
    fun distanceMetersTo(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(this.latitude)
        val lat2 = Math.toRadians(latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(longitude - this.longitude)
        val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
    }

    private companion object { const val EARTH_RADIUS_METERS = 6_371_000.0 }
}

fun List<MetroStation>.nearestTo(latitude: Double, longitude: Double): MetroStation? =
    minByOrNull { it.distanceMetersTo(latitude, longitude) }

fun List<MetroStation>.nearestWithin(latitude: Double, longitude: Double, maxMeters: Double): MetroStation? =
    nearestTo(latitude, longitude)?.takeIf { it.distanceMetersTo(latitude, longitude) <= maxMeters }
