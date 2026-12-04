package com.sreekar.metrofriend.ui.station

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations

fun matchingStations(query: String, choices: List<MetroStation> = MetroStations.all): List<MetroStation> {
    val q = query.trim()
    if (q.isEmpty()) return choices.sortedBy { it.name }
    return choices
        .filter { it.name.contains(q, ignoreCase = true) }
        .sortedWith(compareBy({ !it.name.startsWith(q, ignoreCase = true) }, { it.name }))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationPickerDialog(
    title: String,
    onPick: (MetroStation) -> Unit,
    onDismiss: () -> Unit,
    choices: List<MetroStation> = MetroStations.all,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                )
            },
        ) { padding ->
            StationSearchList(onPick, Modifier.fillMaxSize().padding(padding), choices)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDropdown(
    label: String,
    station: MetroStation?,
    onPick: (MetroStation) -> Unit,
    modifier: Modifier = Modifier,
    choices: List<MetroStation> = MetroStations.all,
    error: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    var query by remember(station) { mutableStateOf(station?.name.orEmpty()) }
    val focus = LocalFocusManager.current
    val matches = if (query == station?.name) matchingStations("", choices) else matchingStations(query, choices)
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = true
            },
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.station_search_hint)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            supportingText = error?.let { { Text(it) } },
            isError = error != null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded && matches.isNotEmpty(),
onDismissRequest = {
                expanded = false
                query = station?.name.orEmpty()
            },
        ) {
            matches.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.name) },
                    leadingIcon = { StationLineDots(choice) },
                    onClick = {
                        onPick(choice)
                        query = choice.name
                        expanded = false
                        focus.clearFocus()
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
fun StationSearchList(
    onPick: (MetroStation) -> Unit,
    modifier: Modifier = Modifier,
    choices: List<MetroStation> = MetroStations.all,
) {
    var query by remember { mutableStateOf("") }
    Column(modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.station_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyColumn {
            items(matchingStations(query, choices), key = { it.id }) { station ->
                ListItem(
                    headlineContent = { Text(station.name) },
                    supportingContent = { Text(station.lines.map { stringResource(it.nameRes) }.joinToString(" · ")) },
                    leadingContent = { StationLineDots(station) },
                    modifier = Modifier.clickable { onPick(station) },
                )
            }
        }
    }
}
