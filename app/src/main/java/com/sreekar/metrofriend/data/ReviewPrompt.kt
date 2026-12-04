package com.sreekar.metrofriend.data

import android.content.Context
import androidx.core.content.edit

interface ReviewPrompt {
    val goodTrips: Int
    fun recordGoodTrip()
    fun tryBegin(): Boolean
    fun finish(asked: Boolean)
}

object ReviewRules {
    const val GOOD_TRIPS_BEFORE_ASKING = 2
    fun due(goodTrips: Int, asked: Boolean): Boolean = !asked && goodTrips >= GOOD_TRIPS_BEFORE_ASKING
}

class LocalReviewPrompt(context: Context) : ReviewPrompt {
    private val prefs = context.applicationContext.getSharedPreferences("review", Context.MODE_PRIVATE)
    private var inProgress = false

    override val goodTrips: Int get() = prefs.getInt(KEY_GOOD_TRIPS, 0)

    override fun recordGoodTrip() {
        prefs.edit { putInt(KEY_GOOD_TRIPS, goodTrips + 1) }
    }

    override fun tryBegin(): Boolean {
        if (inProgress || !ReviewRules.due(goodTrips, prefs.getBoolean(KEY_ASKED, false))) return false
        inProgress = true
        return true
    }

    override fun finish(asked: Boolean) {
        inProgress = false
        if (asked) prefs.edit { putBoolean(KEY_ASKED, true) }
    }

    private companion object {
        const val KEY_GOOD_TRIPS = "good_trips"
        const val KEY_ASKED = "asked"
    }
}
