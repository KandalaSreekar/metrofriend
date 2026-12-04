package com.sreekar.metrofriend.trip

import android.content.Context
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.LanguageRepository
import com.sreekar.metrofriend.stations.MetroLine

interface TripWords {
    fun nextStation(station: String): String
    fun atStation(station: String): String
    fun yourStop(): String
    fun changeTo(line: MetroLine, towards: String): String
    fun offRouteTitle(): String
    fun offRouteDetail(station: String, lastOnRoute: String): String
    fun sentence(text: String): String

    object English : TripWords {
        override fun nextStation(station: String) = "Next station: $station"
        override fun atStation(station: String) = "At $station"
        override fun yourStop() = "This is your stop."
        override fun changeTo(line: MetroLine, towards: String) = "Change to the ${line.displayName} towards $towards."
        override fun offRouteTitle() = "You are off your route"
        override fun offRouteDetail(station: String, lastOnRoute: String) =
            "You are at $station. Your last station on the route was $lastOnRoute."
        override fun sentence(text: String) = if (text.last() in ".?!") text else "$text."
    }
}

class ResourceTripWords(context: Context) : TripWords {
    private val appContext = context.applicationContext
    private val res get() = LanguageRepository.wrap(appContext).resources

    override fun nextStation(station: String) = res.getString(R.string.alert_next_station, station)
    override fun atStation(station: String) = res.getString(R.string.alert_at_station, station)
    override fun yourStop() = res.getString(R.string.alert_your_stop)
    override fun changeTo(line: MetroLine, towards: String) =
        res.getString(R.string.alert_change_to, res.getString(line.nameRes), towards)
    override fun offRouteTitle() = res.getString(R.string.alert_off_route_title)
    override fun offRouteDetail(station: String, lastOnRoute: String) =
        res.getString(R.string.alert_off_route_detail, station, lastOnRoute)
    override fun sentence(text: String): String {
        val end = res.getString(R.string.alert_sentence_end)
        return if (text.last() in ".?!।۔") text else text + end
    }
}
