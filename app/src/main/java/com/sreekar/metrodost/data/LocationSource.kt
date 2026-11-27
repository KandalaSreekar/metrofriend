package com.sreekar.metrodost.data

data class Coordinates(val latitude: Double, val longitude: Double)

interface LocationSource {
    suspend fun current(): Coordinates?
}
