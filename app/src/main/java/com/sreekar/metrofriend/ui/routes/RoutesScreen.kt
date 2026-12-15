package com.sreekar.metrofriend.ui.routes

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.PresetRoute
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.stations.transferKeys
import com.sreekar.metrofriend.trip.TripState
import com.sreekar.metrofriend.ui.map.MetroMap
import com.sreekar.metrofriend.ui.station.routeSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutesScreen(
    presets: List<PresetRoute>,
    trip: TripState?,
    setupComplete: Boolean,
    onAdd: () -> Unit,
    onEdit: (PresetRoute) -> Unit,
    onStart: (PresetRoute) -> Unit,
    onJoinTrip: () -> Unit,
    onEndTrip: () -> Unit,
    onFixSetup: () -> Unit,
    onOpenLog: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMap: () -> Unit,
    onEditGuide: (TransferKey) -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = onOpenLog) { Text(stringResource(R.string.routes_log)) }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
        MetroMap(
            Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 16.dp),
            route = trip?.route,
            interactive = true,
            onExpand = onOpenMap,
        )
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!setupComplete) {
                item { SetupWarningCard(onFixSetup) }
            }
            if (trip != null) {
                item { ActiveTripCard(trip, onEndTrip, onEditGuide) }
            } else {
                item(key = "join-trip") { JoinTripCard(onJoinTrip) }
            }
            item {
                Text(
                    stringResource(R.string.routes_presets_header),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(presets, key = { it.id }) { preset ->
                RouteRow(preset, tripActive = trip != null, onEdit = { onEdit(preset) }, onStart = { onStart(preset) })
            }
            if (presets.isEmpty()) {
                item(key = "slot-first") {
                    RouteSlot(stringResource(R.string.routes_slot_first), onAdd)
                }
            } else {
                item(key = "slot-add") {
                    RouteSlot(stringResource(R.string.routes_add), onAdd)
                }
            }
        }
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
private fun JoinTripCard(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = colors.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_metro),
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.join_trip_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSecondaryContainer,
                )
                Text(
                    stringResource(R.string.join_trip_card_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
            )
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
private fun RouteRow(preset: PresetRoute, tripActive: Boolean, onEdit: () -> Unit, onStart: () -> Unit) {
    val route = RoutePlanner.plan(preset.fromStationId, preset.toStationId)
    val from = MetroStations.byId(preset.fromStationId)?.name.orEmpty()
    val to = MetroStations.byId(preset.toStationId)?.name.orEmpty()
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.routes_edit, preset.name), onClick = onEdit),
    ) {
        Column(Modifier.padding(start = 20.dp, top = 12.dp, end = 12.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(preset.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = onStart, enabled = !tripActive && route != null) {
                    Text(stringResource(R.string.routes_start))
                }
            }
            Spacer(Modifier.height(10.dp))
            RouteLine(
                segments = route?.legs?.map { Color(it.line.color) to it.stops.coerceAtLeast(1) } ?: emptyList(),
                modifier = Modifier.padding(end = 8.dp),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.padding(end = 8.dp)) {
                Text(from, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(to, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
            route?.let {
                Text(routeSummary(it), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RouteSlot(title: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val outline = colors.outline
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    color = outline,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(20.dp.toPx()),
                    style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx()))),
                )
            },
    ) {
        Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.primary)
            }
            Spacer(Modifier.height(10.dp))
            RouteLine(segments = emptyList())
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.routes_slot_hint), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun RouteLine(segments: List<Pair<Color, Int>>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val empty = colors.outline
    val ring = colors.onSurface
    val fill = colors.surfaceContainer
    Canvas(modifier.fillMaxWidth().height(16.dp)) {
        val radius = 6.dp.toPx()
        val track = 4.dp.toPx()
        val ringWidth = 2.5.dp.toPx()
        val y = size.height / 2
        val start = radius
        val end = size.width - radius
        val stops = mutableListOf(start)
        if (segments.isEmpty()) {
            drawLine(empty, Offset(start, y), Offset(end, y), track)
        } else {
            val total = segments.sumOf { it.second }.toFloat()
            var x = start
            segments.forEach { (color, weight) ->
                val next = x + (end - start) * weight / total
                drawLine(color, Offset(x, y), Offset(next, y), track)
                x = next
                stops += x
            }
        }
        if (segments.isEmpty()) stops += end
        val ringColor = if (segments.isEmpty()) empty else ring
        stops.forEach { cx ->
            drawCircle(fill, radius, Offset(cx, y))
            drawCircle(ringColor, radius - ringWidth / 2, Offset(cx, y), style = Stroke(ringWidth))
        }
    }
}
