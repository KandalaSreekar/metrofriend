package com.sreekar.metrofriend.ui.trip

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.GuideStep
import com.sreekar.metrofriend.data.LocationSource
import com.sreekar.metrofriend.stations.TransferKey
import java.io.File
import com.sreekar.metrofriend.data.Place
import com.sreekar.metrofriend.data.PlaceSearch
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.stations.nearestTo
import com.sreekar.metrofriend.stations.nearestWithin
import com.sreekar.metrofriend.ui.routes.StationField
import com.sreekar.metrofriend.ui.station.RoutePreview
import com.sreekar.metrofriend.ui.station.StationLineDots
import com.sreekar.metrofriend.ui.station.StationPickerDialog
import com.sreekar.metrofriend.ui.station.matchingStations
import com.sreekar.metrofriend.ui.station.routeSummary
import kotlinx.coroutines.delay
import java.util.Locale

private data class Destination(val station: MetroStation, val placeName: String?, val walkMeters: Int?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhereToScreen(
    initialFromId: String?,
    placeSearch: PlaceSearch,
    locationSource: LocationSource,
    tripActive: Boolean,
    onStart: (MetroRoute) -> Unit,
    onBack: (() -> Unit)?,
    guides: Map<String, List<GuideStep>> = emptyMap(),
    photoFile: (String) -> File = { File(it) },
    onEditGuide: ((TransferKey) -> Unit)? = null,
) {
    if (onBack != null) BackHandler(onBack = onBack)
    var from by remember(initialFromId) { mutableStateOf(initialFromId?.let(MetroStations::byId)) }
    var pickingFrom by remember { mutableStateOf(false) }
    var nearestMeters by remember { mutableStateOf<Int?>(null) }
    var query by remember { mutableStateOf("") }
    var places by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var destination by remember { mutableStateOf<Destination?>(null) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(query) {
        places = emptyList()
        if (query.trim().length < 3 || !placeSearch.available) return@LaunchedEffect
        delay(SEARCH_DELAY_MS)
        searching = true
        places = runCatching { placeSearch.search(query.trim()) }.getOrDefault(emptyList())
        searching = false
    }
    LaunchedEffect(Unit) { if (onBack != null && destination == null) runCatching { focus.requestFocus() } }
    LaunchedEffect(Unit) {
        if (from != null) return@LaunchedEffect
        val here = locationSource.current() ?: return@LaunchedEffect
        val nearest = MetroStations.all.nearestWithin(here.latitude, here.longitude, MAX_DEFAULT_START_METERS)
            ?: return@LaunchedEffect
        if (from == null) {
            from = nearest
            nearestMeters = nearest.distanceMetersTo(here.latitude, here.longitude).toInt()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.where_to_title)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                StationField(
                    label = stringResource(R.string.edit_route_from),
                    station = from,
                    supporting = nearestMeters?.let { stringResource(R.string.where_to_nearest_you, formatDistance(it)) },
                ) { pickingFrom = true }
                Spacer(Modifier.height(12.dp))
            }
            val selected = destination
            if (selected == null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.where_to_clear))
                            }
                        }
                    },
                    placeholder = { Text(stringResource(R.string.where_to_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
                )
                SearchResults(
                    query = query,
                    places = places,
                    searching = searching,
                    onPickStation = { destination = Destination(it, null, null) },
                    onPickPlace = { place ->
                        val nearest = MetroStations.all.nearestTo(place.latitude, place.longitude) ?: return@SearchResults
                        destination = Destination(
                            nearest,
                            place.name,
                            nearest.distanceMetersTo(place.latitude, place.longitude).toInt(),
                        )
                    },
                )
            } else {
                DestinationDetails(
                    from = from,
                    destination = selected,
                    tripActive = tripActive,
                    onChange = { destination = null },
                    onStart = onStart,
                    guides = guides,
                    photoFile = photoFile,
                    onEditGuide = onEditGuide,
                )
            }
        }
    }

    if (pickingFrom) {
        StationPickerDialog(
            title = stringResource(R.string.edit_route_from),
            onPick = {
                from = it
                nearestMeters = null
                pickingFrom = false
            },
            onDismiss = { pickingFrom = false },
        )
    }
}

@Composable
private fun SearchResults(
    query: String,
    places: List<Place>,
    searching: Boolean,
    onPickStation: (MetroStation) -> Unit,
    onPickPlace: (Place) -> Unit,
) {
    val stations = if (query.isBlank()) emptyList() else matchingStations(query).take(MAX_STATIONS)
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        if (query.isBlank()) {
            item {
                Text(
                    stringResource(R.string.where_to_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        if (stations.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.where_to_stations)) }
            items(stations, key = { "s-" + it.id }) { station ->
                ListItem(
                    headlineContent = { Text(station.name) },
                    supportingContent = { Text(station.lines.map { stringResource(it.nameRes) }.joinToString(" · ")) },
                    leadingContent = { StationLineDots(station) },
                    modifier = Modifier.clickable { onPickStation(station) },
                )
            }
        }
        if (places.isNotEmpty() || searching) {
            item { SectionHeader(stringResource(R.string.where_to_places)) }
        }
        if (searching) {
            item { CircularProgressIndicator(Modifier.padding(16.dp)) }
        }
        items(places, key = { "p-${it.latitude},${it.longitude}" }) { place ->
            val nearest = MetroStations.all.nearestTo(place.latitude, place.longitude)
            ListItem(
                headlineContent = { Text(place.name) },
                supportingContent = {
                    Column {
                        Text(place.address, maxLines = 2)
                        nearest?.let {
                            Text(
                                stringResource(
                                    R.string.where_to_nearest,
                                    it.name,
                                    formatDistance(it.distanceMetersTo(place.latitude, place.longitude).toInt()),
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                leadingContent = { Icon(Icons.Filled.Place, contentDescription = null) },
                modifier = Modifier.clickable { onPickPlace(place) },
            )
        }
    }
}

@Composable
private fun DestinationDetails(
    from: MetroStation?,
    destination: Destination,
    tripActive: Boolean,
    onChange: () -> Unit,
    onStart: (MetroRoute) -> Unit,
    guides: Map<String, List<GuideStep>>,
    photoFile: (String) -> File,
    onEditGuide: ((TransferKey) -> Unit)?,
) {
    val route = from?.let { RoutePlanner.plan(it.id, destination.station.id) }
    Column(Modifier.padding(16.dp)) {
        Text(stringResource(R.string.edit_route_to), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(destination.station.name, style = MaterialTheme.typography.headlineSmall)
        if (destination.placeName != null && destination.walkMeters != null) {
            Text(
                stringResource(R.string.where_to_walk, formatDistance(destination.walkMeters), destination.placeName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onChange) { Text(stringResource(R.string.where_to_change)) }
        Spacer(Modifier.height(8.dp))
        when {
            from == null -> Text(stringResource(R.string.where_to_choose_from))
            from.id == destination.station.id -> Text(stringResource(R.string.where_to_same_station))
            route != null -> {
                Text(routeSummary(route), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                RoutePreview(route, guides = guides, photoFile = photoFile, onEditGuide = onEditGuide)
                Spacer(Modifier.height(24.dp))
                Button(onClick = { onStart(route) }, enabled = !tripActive, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.where_to_start))
                }
                if (tripActive) {
                    Text(
                        stringResource(R.string.where_to_trip_active),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
    )
}

private fun formatDistance(meters: Int): String =
    if (meters < 1000) "$meters m" else String.format(Locale.ENGLISH, "%.1f km", meters / 1000.0)

private const val SEARCH_DELAY_MS = 500L
private const val MAX_STATIONS = 5
private const val MAX_DEFAULT_START_METERS = 10_000.0
