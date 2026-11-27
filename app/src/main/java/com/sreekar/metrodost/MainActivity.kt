package com.sreekar.metrodost

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sreekar.metrodost.data.AuthRepository
import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.data.ThemeMode
import com.sreekar.metrodost.stations.RoutePlanner
import com.sreekar.metrodost.tracking.StationTracker
import com.sreekar.metrodost.ui.auth.SignInScreen
import com.sreekar.metrodost.ui.routes.EditRouteScreen
import com.sreekar.metrodost.ui.routes.RoutesScreen
import com.sreekar.metrodost.ui.setup.SetupScreen
import com.sreekar.metrodost.ui.theme.AppTheme
import com.sreekar.metrodost.ui.trip.WhereToScreen
import kotlinx.coroutines.launch

private sealed interface Screen {
    data object Routes : Screen
    data class EditRoute(val preset: PresetRoute?) : Screen
    data class WhereTo(val fromStationId: String?) : Screen
}

class MainActivity : ComponentActivity() {
    private val whereToRequest: MutableState<String?> = mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        val app = application as App

        setContent {
            val themeMode by app.themeRepository.mode.collectAsStateWithLifecycle()
            AppTheme(themeMode) {
                Surface(Modifier.fillMaxSize()) {
                    val auth = app.authRepository
                    if (auth == null) {
                        NotConfigured()
                    } else {
                        Root(
                            app = app,
                            auth = auth,
                            themeMode = themeMode,
                            whereToRequest = whereToRequest,
                        )
                    }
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
        (application as App).stationBubble.setAppInForeground(true)
        StationTracker.sync(this)
    }

    override fun onStop() {
        (application as App).stationBubble.setAppInForeground(false)
        super.onStop()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_WHERE_TO) {
            whereToRequest.value = intent.getStringExtra(EXTRA_STATION_ID).orEmpty()
        }
    }

    companion object {
        const val ACTION_WHERE_TO = "com.sreekar.metrodost.action.WHERE_TO"
        const val EXTRA_STATION_ID = "com.sreekar.metrodost.extra.STATION_ID"
    }
}

@Composable
private fun Root(
    app: App,
    auth: AuthRepository,
    themeMode: ThemeMode,
    whereToRequest: MutableState<String?>,
) {
    val user by auth.observeUser().collectAsStateWithLifecycle(initialValue = null)
    val setupDone by app.setupRepository.done.collectAsStateWithLifecycle()
    val presets by app.presetRoutes.presets.collectAsStateWithLifecycle()
    val trip by app.tripManager.state.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf<Screen>(Screen.Routes) }
    val scope = rememberCoroutineScope()

    val request = whereToRequest.value
    LaunchedEffect(request) {
        if (request != null) {
            screen = Screen.WhereTo(request.ifEmpty { null })
            whereToRequest.value = null
        }
    }

    when {
        user == null -> SignInScreen(auth)
        !setupDone -> SetupScreen(onFinish = app.setupRepository::markDone)
        else -> when (val current = screen) {
            Screen.Routes -> RoutesScreen(
                presets = presets,
                trip = trip,
                themeMode = themeMode,
                onToggleTheme = { app.themeRepository.set(themeMode.next()) },
                onSignOut = { scope.launch { auth.signOut() } },
                onWhereTo = { screen = Screen.WhereTo(null) },
                onAdd = { screen = Screen.EditRoute(null) },
                onEdit = { screen = Screen.EditRoute(it) },
                onStart = { preset ->
                    RoutePlanner.plan(preset.fromStationId, preset.toStationId)?.let(app.tripManager::start)
                },
                onEndTrip = app.tripManager::stop,
            )
            is Screen.EditRoute -> EditRouteScreen(
                existing = current.preset,
                onSave = {
                    app.presetRoutes.save(it)
                    screen = Screen.Routes
                },
                onDelete = {
                    app.presetRoutes.delete(it.id)
                    screen = Screen.Routes
                },
                onBack = { screen = Screen.Routes },
            )
            is Screen.WhereTo -> WhereToScreen(
                initialFromId = current.fromStationId,
                placeSearch = app.placeSearch,
                locationSource = app.locationSource,
                tripActive = trip != null,
                onStart = {
                    app.tripManager.start(it)
                    screen = Screen.Routes
                },
                onBack = { screen = Screen.Routes },
            )
        }
    }
}

@Composable
private fun NotConfigured() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text("Firebase is not configured.\nAdd app/google-services.json and rebuild (see SETUP.md).")
    }
}
