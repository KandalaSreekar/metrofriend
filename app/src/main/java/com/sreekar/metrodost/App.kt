package com.sreekar.metrodost

import android.app.Application
import com.sreekar.metrodost.bubble.StationBubble
import com.sreekar.metrodost.data.AndroidPlaceSearch
import com.sreekar.metrodost.data.EventLog
import com.sreekar.metrodost.data.FileEventLog
import com.sreekar.metrodost.data.FusedLocationSource
import com.sreekar.metrodost.data.LocalPresetRouteRepository
import com.sreekar.metrodost.data.LocalTransferGuideRepository
import com.sreekar.metrodost.data.LocationSource
import com.sreekar.metrodost.data.PlaceSearch
import com.sreekar.metrodost.data.PresetRouteRepository
import com.sreekar.metrodost.data.SetupRepository
import com.sreekar.metrodost.data.ThemeRepository
import com.sreekar.metrodost.data.TransferGuideRepository
import com.sreekar.metrodost.trip.TripAlerter
import com.sreekar.metrodost.trip.TripManager
import java.io.File

/** Manual dependency container. Swap implementations here (e.g. local storage -> a backend) without touching the UI. */
class App : Application() {
    lateinit var eventLog: EventLog
        private set
    lateinit var themeRepository: ThemeRepository
        private set
    lateinit var setupRepository: SetupRepository
        private set
    lateinit var stationBubble: StationBubble
        private set
    lateinit var presetRoutes: PresetRouteRepository
        private set
    lateinit var placeSearch: PlaceSearch
        private set
    lateinit var locationSource: LocationSource
        private set
    lateinit var tripManager: TripManager
        private set
    lateinit var tripAlerter: TripAlerter
        private set
    lateinit var transferGuides: TransferGuideRepository
        private set

    override fun onCreate() {
        super.onCreate()
        eventLog = FileEventLog(File(filesDir, "event-log.tsv"))
        themeRepository = ThemeRepository(this)
        setupRepository = SetupRepository(this)
        presetRoutes = LocalPresetRouteRepository(this)
        placeSearch = AndroidPlaceSearch(this)
        locationSource = FusedLocationSource(this)
        tripManager = TripManager(this, eventLog)
        transferGuides = LocalTransferGuideRepository(this)
        tripAlerter = TripAlerter(this, { themeRepository.mode.value }, transferGuides, eventLog)
        stationBubble = StationBubble(this, { themeRepository.mode.value }, presetRoutes, tripManager, eventLog)
    }
}
