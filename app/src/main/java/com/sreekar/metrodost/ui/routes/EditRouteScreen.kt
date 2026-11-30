package com.sreekar.metrodost.ui.routes

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sreekar.metrodost.R
import com.sreekar.metrodost.data.GuideStep
import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.data.StopReminder
import com.sreekar.metrodost.stations.TransferKey
import java.io.File
import com.sreekar.metrodost.stations.MetroStation
import com.sreekar.metrodost.stations.MetroStations
import com.sreekar.metrodost.stations.RoutePlanner
import com.sreekar.metrodost.ui.map.MetroMap
import com.sreekar.metrodost.ui.station.RoutePreview
import com.sreekar.metrodost.ui.station.StationLineDots
import com.sreekar.metrodost.ui.station.StationSearchList
import com.sreekar.metrodost.ui.station.routeSummary
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

private enum class Picking { FROM, TO, REMINDER }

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
    var reminderStation by remember { mutableStateOf(existing?.reminder?.stationId?.let(MetroStations::byId)) }
    var reminderMessage by remember { mutableStateOf(existing?.reminder?.message.orEmpty()) }
    var reminderPhone by remember { mutableStateOf(existing?.reminder?.phone.orEmpty()) }
    val route = if (from != null && to != null) RoutePlanner.plan(from!!.id, to!!.id) else null
    val stopChoices = route?.path?.drop(1)?.dropLast(1).orEmpty()
    val reminderOffRoute = reminderStation != null && reminderStation !in stopChoices
    val reminderNoMessage = reminderStation != null && reminderMessage.isBlank()
    val valid = name.isNotBlank() && route != null && !reminderOffRoute && !reminderNoMessage
    val context = LocalContext.current
    val resources = LocalResources.current
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    reminderPhone = cursor.getString(0).orEmpty()
                    val contact = cursor.getString(1)
                    if (reminderMessage.isBlank() && !contact.isNullOrBlank()) {
                        reminderMessage = resources.getString(R.string.reminder_call_message, contact)
                    }
                }
            }
        }
    }

    val formScroll = rememberScrollState()
    BackHandler(enabled = picking != null) { picking = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when (picking) {
                                Picking.FROM -> R.string.edit_route_from
                                Picking.TO -> R.string.edit_route_to
                                Picking.REMINDER -> R.string.reminder_station
                                null -> if (existing == null) R.string.edit_route_new else R.string.edit_route_edit
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { if (picking != null) picking = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (existing != null && picking == null) {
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
                .imePadding(),
        ) {
        MetroMap(
            Modifier.fillMaxWidth().height(240.dp).padding(horizontal = 16.dp),
            route = route,
            from = from,
            to = to,
        )
        val which = picking
        if (which != null) {
            StationSearchList(
                onPick = {
                    when (which) {
                        Picking.FROM -> from = it
                        Picking.TO -> to = it
                        Picking.REMINDER -> reminderStation = it
                    }
                    picking = null
                },
                choices = if (which == Picking.REMINDER) stopChoices else MetroStations.all,
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
            )
        } else {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(formScroll)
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
            if (route != null && (stopChoices.isNotEmpty() || reminderStation != null)) {
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.reminder_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                StationField(
                    stringResource(R.string.reminder_station),
                    reminderStation,
                    supporting = if (reminderOffRoute) stringResource(R.string.reminder_off_route) else null,
                ) { picking = Picking.REMINDER }
                if (reminderStation != null) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reminderMessage,
                        onValueChange = { reminderMessage = it },
                        label = { Text(stringResource(R.string.reminder_message)) },
                        placeholder = { Text(stringResource(R.string.reminder_message_hint)) },
                        isError = reminderNoMessage,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reminderPhone,
                        onValueChange = { reminderPhone = it },
                        label = { Text(stringResource(R.string.reminder_phone)) },
                        supportingText = { Text(stringResource(R.string.reminder_phone_help)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        trailingIcon = {
                            IconButton(onClick = {
                                runCatching {
                                    contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                                }
                            }) {
                                Icon(Icons.Filled.Person, contentDescription = stringResource(R.string.reminder_pick_contact))
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = {
                        reminderStation = null
                        reminderMessage = ""
                        reminderPhone = ""
                    }) { Text(stringResource(R.string.reminder_remove)) }
                }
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
                            reminder = reminderStation?.let {
                                StopReminder(it.id, reminderMessage.trim(), reminderPhone.trim().ifEmpty { null })
                            },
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
        }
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
