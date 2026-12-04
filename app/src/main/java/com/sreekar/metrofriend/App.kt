package com.sreekar.metrofriend

import android.app.Application
import android.content.Context
import com.sreekar.metrofriend.bubble.StationBubble
import com.sreekar.metrofriend.data.AndroidPlaceSearch
import com.sreekar.metrofriend.data.EventLog
import com.sreekar.metrofriend.data.FileEventLog
import com.sreekar.metrofriend.data.FusedLocationSource
import com.sreekar.metrofriend.data.LocalPresetRouteRepository
import com.sreekar.metrofriend.data.LocalTransferGuideRepository
import com.sreekar.metrofriend.data.LocationSource
import com.sreekar.metrofriend.data.PlaceSearch
import com.sreekar.metrofriend.data.PresetRouteRepository
import com.sreekar.metrofriend.data.SetupRepository
import com.sreekar.metrofriend.data.LanguageRepository
import com.sreekar.metrofriend.data.LocalReviewPrompt
import com.sreekar.metrofriend.data.ReviewPrompt
import com.sreekar.metrofriend.data.ThemeRepository
import com.sreekar.metrofriend.data.TransferGuideRepository
import com.sreekar.metrofriend.trip.TripAlerter
import com.sreekar.metrofriend.trip.TripManager
import java.io.File

/** Manual dependency container. Swap implementations here (e.g. local storage -> a backend) without touching the UI. */
class App : Application() {
    lateinit var eventLog: EventLog
        private set
    lateinit var themeRepository: ThemeRepository
        private set
    lateinit var languageRepository: LanguageRepository
        private set
    lateinit var reviewPrompt: ReviewPrompt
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

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LanguageRepository.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        eventLog = FileEventLog(File(filesDir, "event-log.tsv"))
        themeRepository = ThemeRepository(this)
        languageRepository = LanguageRepository(this)
        reviewPrompt = LocalReviewPrompt(this)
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
