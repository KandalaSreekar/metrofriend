package com.sreekar.metrofriend

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sreekar.metrofriend.data.GuideStep
import com.sreekar.metrofriend.data.LanguageRepository
import com.sreekar.metrofriend.data.PresetRoute
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.data.ThemeMode
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.ui.faq.FaqScreen
import com.sreekar.metrofriend.ui.guide.GuideEditorScreen
import com.sreekar.metrofriend.ui.home.HomeTab
import com.sreekar.metrofriend.ui.home.HomeTabBar
import com.sreekar.metrofriend.tracking.StationTracker
import com.sreekar.metrofriend.ui.log.TripLogScreen
import com.sreekar.metrofriend.ui.map.FullMapScreen
import com.sreekar.metrofriend.ui.onboarding.OnboardingScreen
import com.sreekar.metrofriend.ui.review.openPlayListing
import com.sreekar.metrofriend.ui.review.ShareQrScreen
import com.sreekar.metrofriend.ui.review.requestPlayReview
import com.sreekar.metrofriend.ui.review.sendFeedback
import com.sreekar.metrofriend.ui.review.sendShareLink
import com.sreekar.metrofriend.ui.review.shareAvailable
import com.sreekar.metrofriend.ui.routes.EditRouteScreen
import com.sreekar.metrofriend.ui.routes.RoutesScreen
import com.sreekar.metrofriend.ui.settings.SettingsScreen
import com.sreekar.metrofriend.ui.setup.SetupScreen
import com.sreekar.metrofriend.ui.setup.currentSetupState
import com.sreekar.metrofriend.ui.theme.AppTheme
import com.sreekar.metrofriend.ui.times.TimingsScreen
import com.sreekar.metrofriend.ui.trip.JoinTripScreen
import com.sreekar.metrofriend.ui.trip.WhereToScreen

private sealed interface Screen {
    data object Routes : Screen
    data class EditRoute(val preset: PresetRoute?) : Screen
    data object JoinTrip : Screen
    data object Setup : Screen
    data object Log : Screen
    data object Settings : Screen
    data object ShareQr : Screen
    data object FullMap : Screen
    data class EditGuide(val key: TransferKey, val back: Screen) : Screen
}

private val ScreenSaver = Saver<Screen, String>(
    save = {
        when (it) {
            Screen.Settings -> "settings"
            Screen.ShareQr -> "share_qr"
            Screen.FullMap -> "full_map"
            Screen.JoinTrip -> "join_trip"
            else -> "routes"
        }
    },
    restore = {
        when (it) {
            "settings" -> Screen.Settings
            "share_qr" -> Screen.ShareQr
            "full_map" -> Screen.FullMap
            "join_trip" -> Screen.JoinTrip
            else -> Screen.Routes
        }
    },
)

class MainActivity : ComponentActivity() {
    private val whereToRequest: MutableState<String?> = mutableStateOf(null)
    private val guideRequest: MutableState<String?> = mutableStateOf(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageRepository.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent, fresh = savedInstanceState == null)
        val app = application as App

        setContent {
            val themeMode by app.themeRepository.mode.collectAsStateWithLifecycle()
            AppTheme(themeMode) {
                Surface(Modifier.fillMaxSize()) {
                    Root(app = app, themeMode = themeMode, whereToRequest = whereToRequest, guideRequest = guideRequest)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        (application as App).languageRepository.refresh()
        (application as App).stationBubble.setAppInForeground(true)
        StationTracker.sync(this, "App opened")
    }

    override fun onStop() {
        (application as App).stationBubble.setAppInForeground(false)
        super.onStop()
    }

    private fun handleIntent(intent: Intent?, fresh: Boolean = true) {
        when (intent?.action) {
            ACTION_WHERE_TO -> {
                val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
                if (fresh && !fromHistory && intent.getBooleanExtra(EXTRA_END_TRIP, false)) {
                    (application as App).tripManager.stop()
                }
                whereToRequest.value = intent.getStringExtra(EXTRA_STATION_ID).orEmpty()
            }
            ACTION_EDIT_GUIDE -> guideRequest.value = intent.getStringExtra(EXTRA_GUIDE_KEY)
        }
    }

    companion object {
        const val ACTION_WHERE_TO = "com.sreekar.metrofriend.action.WHERE_TO"
        const val EXTRA_STATION_ID = "com.sreekar.metrofriend.extra.STATION_ID"
        const val EXTRA_END_TRIP = "com.sreekar.metrofriend.extra.END_TRIP"
        const val ACTION_EDIT_GUIDE = "com.sreekar.metrofriend.action.EDIT_GUIDE"
        const val EXTRA_GUIDE_KEY = "com.sreekar.metrofriend.extra.GUIDE_KEY"
    }
}

@Composable
private fun Root(
    app: App,
    themeMode: ThemeMode,
    whereToRequest: MutableState<String?>,
    guideRequest: MutableState<String?>,
) {
    val setupDone by app.setupRepository.done.collectAsStateWithLifecycle()
    val presets by app.presetRoutes.presets.collectAsStateWithLifecycle()
    val trip by app.tripManager.state.collectAsStateWithLifecycle()
    val guides by app.transferGuides.guides.collectAsStateWithLifecycle()
    var screen by rememberSaveable(stateSaver = ScreenSaver) { mutableStateOf<Screen>(Screen.Routes) }
    var tab by rememberSaveable { mutableStateOf(HomeTab.HOME) }
    var findFromId by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var setupComplete by remember { mutableStateOf(currentSetupState(context).complete) }
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        setupComplete = currentSetupState(context).complete
        resumes++
        onPauseOrDispose { }
    }
    val activity = LocalActivity.current
    LaunchedEffect(resumes, screen, tab, setupDone, trip == null) {
        if (activity != null && setupDone && trip == null && screen == Screen.Routes && tab == HomeTab.HOME) {
            requestPlayReview(activity, app.reviewPrompt, app.eventLog)
        }
    }

    val request = whereToRequest.value
    LaunchedEffect(request) {
        if (request != null) {
            findFromId = request.ifEmpty { null }
            tab = HomeTab.FIND
            screen = Screen.Routes
            whereToRequest.value = null
        }
    }

    val guideKey = guideRequest.value
    LaunchedEffect(guideKey) {
        if (guideKey != null) {
            TransferKey.parse(guideKey)?.let { screen = Screen.EditGuide(it, Screen.Routes) }
            guideRequest.value = null
        }
    }

    when {
        !setupDone -> OnboardingScreen(onFinish = {
            setupComplete = currentSetupState(context).complete
            app.setupRepository.markDone()
        })
        else -> when (val current = screen) {
            Screen.Routes -> Column(Modifier.fillMaxSize()) {
                if (tab != HomeTab.HOME) BackHandler { tab = HomeTab.HOME }
                Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars)) {
                    when (tab) {
                        HomeTab.HOME -> RoutesScreen(
                            presets = presets,
                            trip = trip,
                            setupComplete = setupComplete,
                            onAdd = { screen = Screen.EditRoute(null) },
                            onEdit = { screen = Screen.EditRoute(it) },
                            onStart = { preset ->
                                RoutePlanner.plan(preset.fromStationId, preset.toStationId)?.let { app.tripManager.start(it, preset.reminder) }
                            },
                            onJoinTrip = { screen = Screen.JoinTrip },
                            onEditGuide = { screen = Screen.EditGuide(it, Screen.Routes) },
                            onEndTrip = app.tripManager::stop,
                            onFixSetup = { screen = Screen.Setup },
                            onOpenLog = { screen = Screen.Log },
                            onOpenSettings = { screen = Screen.Settings },
                            onOpenMap = { screen = Screen.FullMap },
                        )
                        HomeTab.FIND -> WhereToScreen(
                            initialFromId = findFromId,
                            placeSearch = app.placeSearch,
                            locationSource = app.locationSource,
                            tripActive = trip != null,
                            onStart = {
                                app.tripManager.start(it)
                                findFromId = null
                                tab = HomeTab.HOME
                            },
                            onBack = null,
                            guides = guides,
                            photoFile = app.transferGuides::photoFile,
                            onEditGuide = { screen = Screen.EditGuide(it, Screen.Routes) },
                        )
                        HomeTab.TIMES -> TimingsScreen()
                        HomeTab.FAQ -> FaqScreen()
                    }
                }
                HomeTabBar(selected = tab, onSelect = { tab = it })
            }
            Screen.Settings -> {
                val language by app.languageRepository.language.collectAsStateWithLifecycle()
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeMode = app.themeRepository::set,
                    language = language,
                    onLanguage = {
                        app.languageRepository.set(it)
                        if (!app.languageRepository.appliesWithoutRestart) activity?.recreate()
                    },
                    onRate = {
                        app.eventLog.add("REVIEW", "Rate on Google Play tapped in Settings.")
                        openPlayListing(context)
                    },
                    onFeedback = {
                        app.eventLog.add("FEEDBACK", "Send feedback tapped in Settings.")
                        sendFeedback(context)
                    },
                    onShareLink = if (shareAvailable(context)) {
                        {
                            app.eventLog.add("SHARE", "Send a link tapped in Settings.")
                            sendShareLink(context)
                        }
                    } else {
                        null
                    },
                    onShowQr = if (shareAvailable(context)) {
                        {
                            app.eventLog.add("SHARE", "QR code shown.")
                            screen = Screen.ShareQr
                        }
                    } else {
                        null
                    },
                    onBack = { screen = Screen.Routes },
                )
            }
            Screen.ShareQr -> ShareQrScreen(onBack = { screen = Screen.Settings })
            Screen.FullMap -> FullMapScreen(onBack = { screen = Screen.Routes })
            Screen.JoinTrip -> JoinTripScreen(
                presets = presets,
                locationSource = app.locationSource,
                onStart = { route, reminder, startIndex ->
                    app.tripManager.start(route, reminder, startIndex)
                    screen = Screen.Routes
                },
                onBack = { screen = Screen.Routes },
            )
            Screen.Setup -> SetupScreen(onFinish = {
                setupComplete = currentSetupState(context).complete
                screen = Screen.Routes
            })
            Screen.Log -> TripLogScreen(log = app.eventLog, onBack = { screen = Screen.Routes })
            is Screen.EditRoute -> EditRouteScreen(
                existing = current.preset,
                onSave = {
                    app.presetRoutes.save(it)
                    app.eventLog.add("ROUTE", "Route '${it.name}' saved: ${it.logSummary()}.")
                    screen = Screen.Routes
                },
                onDelete = {
                    app.presetRoutes.delete(it.id)
                    app.eventLog.add("ROUTE", "Route '${it.name}' deleted.")
                    screen = Screen.Routes
                },
                onBack = { screen = Screen.Routes },
                guides = guides,
                photoFile = app.transferGuides::photoFile,
                onEditGuide = { screen = Screen.EditGuide(it, current) },
            )
            is Screen.EditGuide -> {
                LaunchedEffect(current.key) {
                    app.eventLog.add("GUIDE", "Guide opened for ${current.key.description}: ${app.transferGuides.steps(current.key).logSummary()}.")
                }
                GuideEditorScreen(
                    key = current.key,
                    repository = app.transferGuides,
                    onBack = {
                        app.eventLog.add("GUIDE", "Guide closed for ${current.key.description}: ${app.transferGuides.steps(current.key).logSummary()}.")
                        screen = current.back
                    },
                )
            }
        }
    }
}

private fun PresetRoute.logSummary(): String {
    val from = MetroStations.byId(fromStationId)?.name ?: fromStationId
    val to = MetroStations.byId(toStationId)?.name ?: toStationId
    val reminderText = reminder?.let { r ->
        val at = MetroStations.byId(r.stationId)?.name ?: r.stationId
        ", reminder at $at" + if (r.phone != null) " with a Call button" else ""
    }.orEmpty()
    return "$from to $to$reminderText"
}

private fun List<GuideStep>.logSummary(): String =
    "$size steps, ${count { it.photo != null }} photos"
