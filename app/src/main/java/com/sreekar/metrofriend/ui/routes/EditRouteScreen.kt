package com.sreekar.metrofriend.ui.routes

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.GuideStep
import com.sreekar.metrofriend.data.PresetRoute
import com.sreekar.metrofriend.data.StopReminder
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.RoutePlanner
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.ui.map.MetroMap
import com.sreekar.metrofriend.ui.station.RoutePreview
import com.sreekar.metrofriend.ui.station.StationDropdown
import com.sreekar.metrofriend.ui.station.StationLineDots
import com.sreekar.metrofriend.ui.station.routeSummary
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditRouteScreen(
    existing: PresetRoute?,
    suggestedName: String = "",
    onSave: (PresetRoute) -> Unit,
    onDelete: (PresetRoute) -> Unit,
    onBack: () -> Unit,
    guides: Map<String, List<GuideStep>> = emptyMap(),
    photoFile: (String) -> File = { File(it) },
    onEditGuide: ((TransferKey) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    var name by remember { mutableStateOf(existing?.name ?: suggestedName) }
    var from by remember { mutableStateOf(existing?.fromStationId?.let(MetroStations::byId)) }
    var to by remember { mutableStateOf(existing?.toStationId?.let(MetroStations::byId)) }
    var reminderStation by remember { mutableStateOf(existing?.reminder?.stationId?.let(MetroStations::byId)) }
    var reminderMessage by remember { mutableStateOf(existing?.reminder?.message.orEmpty()) }
    var reminderPhone by remember { mutableStateOf(existing?.reminder?.phone.orEmpty()) }
    var reminderOpen by remember { mutableStateOf(existing?.reminder != null) }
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
    val save = {
        onSave(
            PresetRoute(
                id = existing?.id ?: UUID.randomUUID().toString(),
                name = name.trim(),
                fromStationId = from!!.id,
                toStationId = to!!.id,
                reminder = reminderStation?.let {
                    StopReminder(it.id, reminderMessage.trim(), reminderPhone.trim().ifEmpty { null })
                },
            ),
        )
    }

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
            StationDropdown(
                label = stringResource(R.string.edit_route_from),
                station = from,
                onPick = { from = it },
                error = if (from != null && from == to) stringResource(R.string.edit_route_same_station) else null,
            )
            Spacer(Modifier.height(8.dp))
            StationDropdown(
                label = stringResource(R.string.edit_route_to),
                station = to,
                onPick = { to = it },
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.edit_route_name)) },
                placeholder = { Text(stringResource(R.string.edit_route_name_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (valid) save() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            if (!reminderOpen) {
                OutlinedButton(
                    onClick = { reminderOpen = true },
                    enabled = stopChoices.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.reminder_add))
                }
                if (route != null && stopChoices.isEmpty()) {
                    Text(
                        stringResource(R.string.reminder_no_stops),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            } else {
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.reminder_help),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        StationDropdown(
                            label = stringResource(R.string.reminder_station),
                            station = reminderStation,
                            onPick = { reminderStation = it },
                            choices = stopChoices,
                            error = if (reminderOffRoute) stringResource(R.string.reminder_off_route) else null,
                        )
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
                            reminderOpen = false
                            reminderStation = null
                            reminderMessage = ""
                            reminderPhone = ""
                        }) { Text(stringResource(R.string.reminder_remove)) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = save, enabled = valid, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.edit_route_save))
            }
            Spacer(Modifier.height(24.dp))
            MetroMap(
                Modifier.fillMaxWidth().height(240.dp),
                route = route,
                from = from,
                to = to,
            )
            if (route != null) {
                Spacer(Modifier.height(24.dp))
                Text(routeSummary(route), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                RoutePreview(route, guides = guides, photoFile = photoFile, onEditGuide = onEditGuide)
            }
        }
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
