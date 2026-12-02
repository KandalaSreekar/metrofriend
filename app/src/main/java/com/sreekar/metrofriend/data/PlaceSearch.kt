package com.sreekar.metrofriend.data

data class Place(val name: String, val address: String, val latitude: Double, val longitude: Double)

interface PlaceSearch {
    val available: Boolean
    suspend fun search(query: String): List<Place>
}
