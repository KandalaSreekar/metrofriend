package com.sreekar.metrodost.ui.routes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sreekar.metrodost.R
import com.sreekar.metrodost.data.GuideStep
import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.stations.TransferKey
import java.io.File
import com.sreekar.metrodost.stations.MetroStation
import com.sreekar.metrodost.stations.MetroStations
import com.sreekar.metrodost.stations.RoutePlanner
import com.sreekar.metrodost.ui.station.RoutePreview
import com.sreekar.metrodost.ui.station.StationLineDots
import com.sreekar.metrodost.ui.station.StationPickerDialog
import com.sreekar.metrodost.ui.station.routeSummary
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private enum class Picking { FROM, TO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRouteScreen(
    existing: PresetRoute?,
    onSave: (PresetRoute) -> Unit,
    onDelete: (PresetRoute) -> Unit,
    onBack: () -> Unit,
    guides: Map<String, List<GuideStep>> = emptyMap(),
    photoFile: (String) -> File = { File(it) },
    onEditGuide: ((TransferKey) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var from by remember { mutableStateOf(existing?.fromStationId?.let(MetroStations::byId)) }
    var to by remember { mutableStateOf(existing?.toStationId?.let(MetroStations::byId)) }
    var departure by remember { mutableStateOf(existing?.departure ?: LocalTime.of(9, 0)) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    var pickingTime by remember { mutableStateOf(false) }
    val route = if (from != null && to != null) RoutePlanner.plan(from!!.id, to!!.id) else null
    val valid = name.isNotBlank() && route != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (existing == null) R.string.edit_route_new else R.string.edit_route_edit)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { onDelete(existing) }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.edit_route_delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.edit_route_name)) },
                placeholder = { Text(stringResource(R.string.edit_route_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            StationField(stringResource(R.string.edit_route_from), from) { picking = Picking.FROM }
            Spacer(Modifier.height(8.dp))
            StationField(stringResource(R.string.edit_route_to), to) { picking = Picking.TO }
            Spacer(Modifier.height(8.dp))
            Surface(onClick = { pickingTime = true }, shape = MaterialTheme.shapes.medium, tonalElevation = 2.dp) {
                ListItem(
                    overlineContent = { Text(stringResource(R.string.edit_route_time)) },
                    headlineContent = { Text(departure.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))) },
                    supportingContent = { Text(stringResource(R.string.edit_route_time_help)) },
                )
            }
            if (from != null && from == to) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.edit_route_same_station), color = MaterialTheme.colorScheme.error)
            }
            if (route != null) {
                Spacer(Modifier.height(24.dp))
                Text(routeSummary(route), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                RoutePreview(route, guides = guides, photoFile = photoFile, onEditGuide = onEditGuide)
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    onSave(
                        PresetRoute(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            fromStationId = from!!.id,
                            toStationId = to!!.id,
                            departure = departure,
                        ),
                    )
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.edit_route_save))
            }
        }
    }

    picking?.let { which ->
        StationPickerDialog(
            title = stringResource(if (which == Picking.FROM) R.string.edit_route_from else R.string.edit_route_to),
            onPick = {
                if (which == Picking.FROM) from = it else to = it
                picking = null
            },
            onDismiss = { picking = null },
        )
    }

    if (pickingTime) {
        val state = rememberTimePickerState(initialHour = departure.hour, initialMinute = departure.minute)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text(stringResource(R.string.edit_route_time)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    departure = LocalTime.of(state.hour, state.minute)
                    pickingTime = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { pickingTime = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun StationField(label: String, station: MetroStation?, supporting: String? = null, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.medium, tonalElevation = 2.dp) {
        ListItem(
            overlineContent = { Text(label) },
            headlineContent = { Text(station?.name ?: stringResource(R.string.edit_route_choose_station)) },
            supportingContent = supporting?.let { { Text(it) } },
            leadingContent = station?.let { { StationLineDots(it) } },
        )
    }
}
