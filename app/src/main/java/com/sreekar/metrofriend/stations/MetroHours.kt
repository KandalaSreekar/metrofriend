package com.sreekar.metrofriend.stations

import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object MetroHours {
    val ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    val OPEN: LocalTime = LocalTime.of(6, 0)
    val CLOSE: LocalTime = LocalTime.of(23, 0)

    fun isOpen(now: ZonedDateTime): Boolean {
        val time = now.withZoneSameInstant(ZONE).toLocalTime()
        return !time.isBefore(OPEN) && time.isBefore(CLOSE)
    }

    fun nextChange(now: ZonedDateTime): ZonedDateTime {
        val local = now.withZoneSameInstant(ZONE)
        val today = local.toLocalDate()
        return when {
            local.toLocalTime().isBefore(OPEN) -> today.atTime(OPEN).atZone(ZONE)
            isOpen(local) -> today.atTime(CLOSE).atZone(ZONE)
            else -> today.plusDays(1).atTime(OPEN).atZone(ZONE)
        }
    }
}
