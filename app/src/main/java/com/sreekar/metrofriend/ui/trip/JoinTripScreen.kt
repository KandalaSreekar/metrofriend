package com.sreekar.metrofriend.ui.trip

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.Coordinates
import com.sreekar.metrofriend.data.LocationSource
import com.sreekar.metrofriend.data.PresetRoute
import com.sreekar.metrofriend.data.StopReminder
import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.stations.nearestWithin
import com.sreekar.metrofriend.trip.RouteMatch
import com.sreekar.metrofriend.trip.RoutePosition
import com.sreekar.metrofriend.ui.station.StationPickerDialog
import kotlinx.coroutines.launch

private sealed interface JoinTarget {
    data class Preset(val preset: PresetRoute, val route: MetroRoute) : JoinTarget
    data class Custom(val to: MetroStation, val from: MetroStation?) : JoinTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JoinTripScreen(
    presets: List<PresetRoute>,
    locationSource: LocationSource,
    onStart: (MetroRoute, StopReminder?, Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var coords by remember { mutableStateOf<Coordinates?>(null) }
    var locating by remember { mutableStateOf(true) }
    var locationRefreshCount by remember { mutableIntStateOf(0) }

    var target by remember { mutableStateOf<JoinTarget?>(null) }
    var pickingDestination by remember { mutableStateOf(false) }
    var pickingCustomFrom by remember { mutableStateOf(false) }
    var selectedNextIndex by remember { mutableStateOf<Int?>(null) }
    var gpsMatch by remember { mutableStateOf<RouteMatch?>(null) }

    val activeRoute: MetroRoute? = remember(target, coords) {
        when (val t = target) {
            is JoinTarget.Preset -> t.route
            is JoinTarget.Custom -> {
                val from = t.from ?: coords?.let {
                    MetroStations.all.nearestWithin(it.latitude, it.longitude, MAX_CUSTOM_START_METERS)
                }?.takeIf { it.id != t.to.id }
                from?.let { RoutePlanner.plan(it.id, t.to.id) }
            }
            null -> null
        }
    }
    val activeReminder: StopReminder? = (target as? JoinTarget.Preset)?.preset?.reminder

    fun refreshLocation() {
        scope.launch {
            locating = true
            coords = runCatching { locationSource.fresh() }.getOrNull()
            locating = false
            locationRefreshCount++
        }
    }

    LaunchedEffect(Unit) { refreshLocation() }

    LaunchedEffect(activeRoute, coords, locationRefreshCount) {
        val route = activeRoute
        if (route == null) {
            gpsMatch = null
            selectedNextIndex = null
            return@LaunchedEffect
        }
        val here = coords
        val match = here?.let { RoutePosition.locate(route, it.latitude, it.longitude) }
        gpsMatch = match
        val nextIdx = match?.nextIndex ?: 1.coerceAtMost(route.path.lastIndex)
        selectedNextIndex = nextIdx
        val itemIndex = (nextIdx - 1).coerceAtLeast(0)
        listState.animateScrollToItem(itemIndex)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.join_trip_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = ::refreshLocation, enabled = !locating) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.join_trip_refresh_gps))
                    }
                },
            )
        },
        bottomBar = {
            val route = activeRoute
            val nextIdx = selectedNextIndex
            if (route != null && nextIdx != null && nextIdx in 1..route.path.lastIndex) {
                val startIndex = nextIdx - 1
                val stopsLeft = route.path.lastIndex - startIndex
                val nextStation = route.path[nextIdx]
                Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.trip_notification_text,
                                stopsLeft,
                                nextStation.name,
                                stopsLeft,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onStart(route, activeReminder, startIndex) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.join_trip_start))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    stringResource(R.string.join_trip_where_heading),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { preset ->
                        val planned = remember(preset.fromStationId, preset.toStationId) {
                            RoutePlanner.plan(preset.fromStationId, preset.toStationId)
                        }
                        if (planned != null) {
                            val selected = (target as? JoinTarget.Preset)?.preset?.id == preset.id
                            FilterChip(
                                selected = selected,
                                onClick = { target = JoinTarget.Preset(preset, planned) },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.join_trip_preset_chip,
                                            preset.name,
                                            planned.to.name,
                                        ),
                                    )
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                    val customTarget = target as? JoinTarget.Custom
                    FilterChip(
                        selected = customTarget != null,
                        onClick = { pickingDestination = true },
                        label = {
                            Text(
                                customTarget?.let { stringResource(R.string.join_trip_to_station, it.to.name) }
                                    ?: stringResource(R.string.station_card_somewhere_else),
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                    )
                }
            }

            if (target == null) {
                Text(
                    stringResource(R.string.join_trip_pick_route_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            } else {
                HorizontalDivider(Modifier.padding(top = 8.dp))
                val custom = target as? JoinTarget.Custom
                if (activeRoute == null && custom != null) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.join_trip_need_current_station),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { pickingCustomFrom = true }) {
                            Text(stringResource(R.string.join_trip_choose_current_station))
                        }
                    }
                } else if (activeRoute != null) {
                    val path = activeRoute.path
                    val lineAtIndex = remember(activeRoute) { buildLineMap(activeRoute) }
                    val transferIndices = remember(activeRoute) {
                        activeRoute.legs.dropLast(1)
                            .runningFold(0) { sum, leg -> sum + leg.stops }
                            .drop(1)
                            .toSet()
                    }
                    val reminderIndex = remember(activeRoute, activeReminder) {
                        activeReminder?.stationId?.let { id ->
                            path.indices.firstOrNull { it in 1 until path.lastIndex && path[it].id == id }
                        }
                    }

                    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                stringResource(R.string.join_trip_next_stop_heading),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (custom != null) {
                                TextButton(onClick = { pickingCustomFrom = true }) {
                                    Text(stringResource(R.string.join_trip_change_start))
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LocationStatusLine(
                            locating = locating,
                            match = gpsMatch,
                            route = activeRoute,
                        )
                    }

                    val selectableStations = path.drop(1)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    ) {
                        itemsIndexed(selectableStations, key = { idx, s -> "${idx + 1}-${s.id}" }) { offset, station ->
                            val pathIndex = offset + 1
                            val isSelected = selectedNextIndex == pathIndex
                            val isPassed = selectedNextIndex != null && pathIndex < selectedNextIndex!!
                            val isGps = gpsMatch?.nextIndex == pathIndex && gpsMatch?.alreadyAtDestination == false
                            val isTransfer = pathIndex in transferIndices
                            val isDestination = pathIndex == path.lastIndex
                            val hasReminder = reminderIndex == pathIndex
                            val line = lineAtIndex[pathIndex]
                            val nextLine = lineAtIndex.getOrNull(pathIndex + 1)

                            StationStopRow(
                                station = station,
                                lineColor = Color(line.color),
                                nextLineColor = nextLine?.let { Color(it.color) },
                                isFirst = offset == 0,
                                isLast = isDestination,
                                isSelected = isSelected,
                                isPassed = isPassed,
                                isGpsDetected = isGps,
                                isTransfer = isTransfer,
                                isDestination = isDestination,
                                hasReminder = hasReminder,
                                onClick = { selectedNextIndex = pathIndex },
                            )
                        }
                    }
                }
            }
        }
    }

    if (pickingDestination) {
        StationPickerDialog(
            title = stringResource(R.string.join_trip_where_heading),
            onPick = { station ->
                pickingDestination = false
                target = JoinTarget.Custom(to = station, from = null)
            },
            onDismiss = { pickingDestination = false },
        )
    }

    if (pickingCustomFrom) {
        val currentCustom = target as? JoinTarget.Custom
        StationPickerDialog(
            title = stringResource(R.string.join_trip_choose_current_station),
            onPick = { station ->
                pickingCustomFrom = false
                if (currentCustom != null && station.id != currentCustom.to.id) {
                    target = currentCustom.copy(from = station)
                }
            },
            onDismiss = { pickingCustomFrom = false },
        )
    }
}

@Composable
private fun LocationStatusLine(
    locating: Boolean,
    match: RouteMatch?,
    route: MetroRoute,
) {
    val colors = MaterialTheme.colorScheme
    when {
        locating -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text(
                stringResource(R.string.join_trip_locating),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        match?.alreadyAtDestination == true -> Text(
            stringResource(R.string.join_trip_already_at_destination, route.to.name),
            style = MaterialTheme.typography.bodySmall,
            color = colors.error,
        )
        match != null -> Text(
            stringResource(R.string.join_trip_gps_detected, route.path[match.nextIndex].name),
            style = MaterialTheme.typography.bodySmall,
            color = colors.primary,
        )
        else -> Text(
            stringResource(R.string.join_trip_tap_next_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun StationStopRow(
    station: MetroStation,
    lineColor: Color,
    nextLineColor: Color?,
    isFirst: Boolean,
    isLast: Boolean,
    isSelected: Boolean,
    isPassed: Boolean,
    isGpsDetected: Boolean,
    isTransfer: Boolean,
    isDestination: Boolean,
    hasReminder: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = if (isSelected) colors.primaryContainer else Color.Transparent
    val textColor = when {
        isSelected -> colors.onPrimaryContainer
        isPassed -> colors.onSurfaceVariant.copy(alpha = 0.55f)
        else -> colors.onSurface
    }
    val dotFill = if (isSelected) colors.primary else colors.surface

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Box(Modifier.width(24.dp).height(36.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2
                    val cy = size.height / 2
                    val stroke = 3.5.dp.toPx()
                    val topColor = if (isPassed) lineColor.copy(alpha = 0.35f) else lineColor
                    val bottomBase = nextLineColor ?: lineColor
                    val bottomColor = if (isPassed) bottomBase.copy(alpha = 0.35f) else bottomBase
                    if (!isFirst) {
                        drawLine(topColor, Offset(cx, 0f), Offset(cx, cy), strokeWidth = stroke)
                    }
                    if (!isLast) {
                        drawLine(bottomColor, Offset(cx, cy), Offset(cx, size.height), strokeWidth = stroke)
                    }
                    val radius = if (isSelected || isTransfer || isDestination) 6.5.dp.toPx() else 5.dp.toPx()
                    drawCircle(dotFill, radius, Offset(cx, cy))
                    drawCircle(
                        color = if (isSelected) colors.primary else topColor,
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(2.5.dp.toPx()),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = textColor,
                )
                val tags = buildList {
                    if (isGpsDetected) add(stringResource(R.string.join_trip_badge_gps))
                    if (isTransfer) add(stringResource(R.string.join_trip_badge_transfer))
                    if (hasReminder) add(stringResource(R.string.join_trip_badge_reminder))
                    if (isDestination) add(stringResource(R.string.join_trip_badge_destination))
                }
                if (tags.isNotEmpty()) {
                    Text(
                        text = tags.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                    )
                }
            }
            if (isSelected) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.primary,
                ) {
                    Text(
                        text = stringResource(R.string.join_trip_next_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private fun buildLineMap(route: MetroRoute): List<MetroLine> {
    val lines = mutableListOf<MetroLine>()
    route.legs.forEachIndexed { legIndex, leg ->
        leg.stations.forEachIndexed { stationIndex, _ ->
            if (legIndex == 0 || stationIndex > 0) {
                lines += leg.line
            }
        }
    }
    return lines
}

private const val MAX_CUSTOM_START_METERS = 10_000.0
