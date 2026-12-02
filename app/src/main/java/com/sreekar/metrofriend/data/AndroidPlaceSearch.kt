package com.sreekar.metrofriend.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class AndroidPlaceSearch(context: Context) : PlaceSearch {
    private val geocoder = Geocoder(context.applicationContext, Locale.ENGLISH)

    override val available: Boolean get() = Geocoder.isPresent()

    override suspend fun search(query: String): List<Place> {
        if (query.isBlank() || !available) return emptyList()
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocationName(
                    "$query, Hyderabad",
                    MAX_RESULTS,
                    SOUTH,
                    WEST,
                    NORTH,
                    EAST,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) = continuation.resume(addresses)
                        override fun onError(errorMessage: String?) = continuation.resume(emptyList())
                    },
                )
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocationName("$query, Hyderabad", MAX_RESULTS, SOUTH, WEST, NORTH, EAST) }
                    .getOrNull()
                    .orEmpty()
            }
        }
        return addresses
            .filter { it.hasLatitude() && it.hasLongitude() }
            .map {
                Place(
                    name = it.featureName ?: query,
                    address = (0..it.maxAddressLineIndex).joinToString(", ") { i -> it.getAddressLine(i) },
                    latitude = it.latitude,
                    longitude = it.longitude,
                )
            }
    }

    private companion object {
        const val MAX_RESULTS = 5
        const val SOUTH = 17.2
        const val WEST = 78.2
        const val NORTH = 17.65
        const val EAST = 78.75
    }
}
