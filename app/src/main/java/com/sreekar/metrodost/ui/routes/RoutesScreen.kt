package com.sreekar.metrodost.ui.routes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sreekar.metrodost.R
import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.data.ThemeMode
import com.sreekar.metrodost.stations.MetroStations
import com.sreekar.metrodost.stations.RoutePlanner
import com.sreekar.metrodost.stations.TransferKey
import com.sreekar.metrodost.stations.transferKeys
import com.sreekar.metrodost.trip.TripState
import com.sreekar.metrodost.ui.map.MetroMap
import com.sreekar.metrodost.ui.station.routeSummary
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(
    presets: List<PresetRoute>,
    trip: TripState?,
    setupComplete: Boolean,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
    onWhereTo: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (PresetRoute) -> Unit,
    onStart: (PresetRoute) -> Unit,
    onEndTrip: () -> Unit,
    onFixSetup: () -> Unit,
    onOpenLog: () -> Unit,
    onEditGuide: (TransferKey) -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = onOpenLog) { Text(stringResource(R.string.routes_log)) }
                    TextButton(onClick = onToggleTheme) {
                        Text(
                            stringResource(
                                when (themeMode) {
                                    ThemeMode.SYSTEM -> R.string.theme_auto
                                    ThemeMode.LIGHT -> R.string.theme_light
                                    ThemeMode.DARK -> R.string.theme_dark
                                },
                            ),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAdd,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.routes_add)) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        MetroMap(
            Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 16.dp),
            route = trip?.route,
            interactive = true,
        )
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!setupComplete) {
                item { SetupWarningCard(onFixSetup) }
            }
            if (trip != null) {
                item { ActiveTripCard(trip, onEndTrip, onEditGuide) }
            }
            item { WhereToField(onWhereTo) }
            item {
                Text(
                    stringResource(R.string.routes_presets_header),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            if (presets.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.routes_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(presets, key = { it.id }) { preset ->
                PresetCard(preset, tripActive = trip != null, onEdit = { onEdit(preset) }, onStart = { onStart(preset) })
            }
        }
        }
    }
}

@Composable
private fun WhereToField(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.where_to_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SetupWarningCard(onFix: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.errorContainer)) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(stringResource(R.string.routes_setup_warning_title), style = MaterialTheme.typography.titleMedium, color = colors.onErrorContainer)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.routes_setup_warning_body), style = MaterialTheme.typography.bodyMedium, color = colors.onErrorContainer)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onFix) { Text(stringResource(R.string.routes_setup_fix)) }
        }
    }
}

@Composable
private fun ActiveTripCard(trip: TripState, onEndTrip: () -> Unit, onEditGuide: (TransferKey) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colors.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(stringResource(R.string.trip_active_label), style = MaterialTheme.typography.labelLarge, color = colors.primary)
            Text(
                stringResource(R.string.trip_notification_title, trip.route.to.name),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPrimaryContainer,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                pluralStringResource(R.plurals.trip_notification_text, trip.stopsLeft, trip.next?.name ?: trip.route.to.name, trip.stopsLeft),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer,
            )
            trip.route.transferKeys.forEach { key ->
                TextButton(onClick = { onEditGuide(key) }) {
                    Text(stringResource(R.string.trip_guide_button, key.station.name))
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onEndTrip) { Text(stringResource(R.string.trip_end)) }
        }
    }
}

@Composable
private fun PresetCard(preset: PresetRoute, tripActive: Boolean, onEdit: () -> Unit, onStart: () -> Unit) {
    val route = RoutePlanner.plan(preset.fromStationId, preset.toStationId)
    val from = MetroStations.byId(preset.fromStationId)?.name.orEmpty()
    val to = MetroStations.byId(preset.toStationId)?.name.orEmpty()
    val time = preset.departure.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    Card(Modifier.fillMaxWidth().clickable(onClick = onEdit)) {
        Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(preset.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.routes_edit, preset.name))
                }
            }
            Text(stringResource(R.string.route_from_to, from, to), style = MaterialTheme.typography.bodyLarge)
            Text(
                listOfNotNull(stringResource(R.string.routes_usual_time, time), route?.let { routeSummary(it) }).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onStart, enabled = !tripActive && route != null) {
                Text(stringResource(R.string.routes_start))
            }
        }
    }
}
