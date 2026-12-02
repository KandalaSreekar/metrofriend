package com.sreekar.metrofriend.ui.setup

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.tracking.StationTracker
import com.sreekar.metrofriend.tracking.TrackingPermissions

data class SetupState(
    val location: Boolean,
    val backgroundLocation: Boolean,
    val overlay: Boolean,
    val notifications: Boolean,
    val battery: Boolean,
    val locationDenied: Boolean,
) {
    val complete: Boolean get() = location && backgroundLocation && overlay && notifications && battery
}

fun currentSetupState(context: Context, locationDenied: Boolean = false) = SetupState(
    location = TrackingPermissions.hasLocation(context),
    backgroundLocation = TrackingPermissions.hasBackgroundLocation(context),
    overlay = TrackingPermissions.canDrawOverlays(context),
    notifications = TrackingPermissions.hasNotifications(context),
    battery = TrackingPermissions.ignoresBatteryOptimizations(context),
    locationDenied = locationDenied,
)

@Composable
fun SetupScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    fun read(denied: Boolean = false) = currentSetupState(context, denied)
    var state by remember { mutableStateOf(read()) }
    var showDisclosure by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        state = read(state.locationDenied)
        StationTracker.sync(context, "Setup")
        onPauseOrDispose { }
    }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        state = read(denied = !TrackingPermissions.hasLocation(context))
    }
    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        state = read(state.locationDenied)
        StationTracker.sync(context, "Setup")
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) context.startActivity(TrackingPermissions.appSettingsIntent(context))
        state = read(state.locationDenied)
    }

    SetupContent(
        state = state,
        onAllowLocation = {
            if (state.locationDenied) {
                context.startActivity(TrackingPermissions.appSettingsIntent(context))
            } else {
                locationLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
            }
        },
        onAllowBackground = { showDisclosure = true },
        onAllowOverlay = { context.startActivity(TrackingPermissions.overlaySettingsIntent(context)) },
        onAllowNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onAllowBattery = {
            try {
                context.startActivity(TrackingPermissions.batteryOptimizationIntent(context))
            } catch (_: ActivityNotFoundException) {
                context.startActivity(TrackingPermissions.appSettingsIntent(context))
            }
        },
        onFinish = onFinish,
    )

    if (showDisclosure) {
        BackgroundLocationDisclosure(
            onAgree = {
                showDisclosure = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            },
            onDecline = { showDisclosure = false },
        )
    }
}

@Composable
fun SetupContent(
    state: SetupState,
    onAllowLocation: () -> Unit,
    onAllowBackground: () -> Unit,
    onAllowOverlay: () -> Unit,
    onAllowNotifications: () -> Unit,
    onAllowBattery: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.setup_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            SetupStep(
                number = 1,
                title = stringResource(R.string.setup_location_title),
                body = stringResource(R.string.setup_location_body),
                done = state.location,
                enabled = true,
                actionLabel = stringResource(
                    if (state.locationDenied) R.string.setup_open_settings else R.string.setup_allow,
                ),
                onAction = onAllowLocation,
            )
            Spacer(Modifier.height(12.dp))
            SetupStep(
                number = 2,
                title = stringResource(R.string.setup_background_title),
                body = stringResource(R.string.setup_background_body),
                done = state.backgroundLocation,
                enabled = state.location,
                actionLabel = stringResource(R.string.setup_allow),
                onAction = onAllowBackground,
            )
            Spacer(Modifier.height(12.dp))
            SetupStep(
                number = 3,
                title = stringResource(R.string.setup_overlay_title),
                body = stringResource(R.string.setup_overlay_body),
                done = state.overlay,
                enabled = true,
                actionLabel = stringResource(R.string.setup_allow),
                onAction = onAllowOverlay,
            )
            Spacer(Modifier.height(12.dp))
            SetupStep(
                number = 4,
                title = stringResource(R.string.setup_notifications_title),
                body = stringResource(R.string.setup_notifications_body),
                done = state.notifications,
                enabled = true,
                actionLabel = stringResource(R.string.setup_allow),
                onAction = onAllowNotifications,
            )
            Spacer(Modifier.height(12.dp))
            SetupStep(
                number = 5,
                title = stringResource(R.string.setup_battery_title),
                body = stringResource(R.string.setup_battery_body),
                done = state.battery,
                enabled = true,
                actionLabel = stringResource(R.string.setup_allow),
                onAction = onAllowBattery,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                MetroStations.ATTRIBUTION,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onFinish, enabled = state.complete, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.setup_continue))
        }
        if (!state.complete) {
            TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.setup_later))
            }
        }
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    body: String,
    done: Boolean,
    enabled: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Surface(
                shape = CircleShape,
                color = if (done) colors.primary else colors.secondaryContainer,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (done) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.setup_done), tint = colors.onPrimary)
                    } else {
                        Text(number.toString(), color = colors.onSecondaryContainer, textAlign = TextAlign.Center)
                    }
                }
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (!done) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = onAction, enabled = enabled) { Text(actionLabel) }
                }
            }
        }
    }
}

@Composable
private fun BackgroundLocationDisclosure(onAgree: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.disclosure_title)) },
        text = { Text(stringResource(R.string.disclosure_body)) },
        confirmButton = { TextButton(onClick = onAgree) { Text(stringResource(R.string.disclosure_agree)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.disclosure_decline)) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun SetupContentPreview() {
    MaterialTheme {
        SetupContent(
            state = SetupState(
                location = true,
                backgroundLocation = false,
                overlay = false,
                notifications = false,
                battery = false,
                locationDenied = false,
            ),
            onAllowLocation = {},
            onAllowBackground = {},
            onAllowOverlay = {},
            onAllowNotifications = {},
            onAllowBattery = {},
            onFinish = {},
        )
    }
}
