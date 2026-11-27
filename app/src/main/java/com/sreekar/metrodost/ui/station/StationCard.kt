package com.sreekar.metrodost.ui.station

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sreekar.metrodost.R
import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.stations.MetroRoute
import com.sreekar.metrodost.stations.MetroStation
import com.sreekar.metrodost.stations.MetroStations
import com.sreekar.metrodost.stations.RoutePlanner
import java.time.LocalTime

@Composable
fun StationCardOverlay(
    station: MetroStation,
    suggestion: PresetRoute?,
    suggestedRoute: MetroRoute?,
    onStartSuggestion: () -> Unit,
    onSomewhereElse: () -> Unit,
    onNotTakingMetro: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
    ) {
        StationCard(
            station = station,
            suggestion = suggestion,
            suggestedRoute = suggestedRoute,
            onStartSuggestion = onStartSuggestion,
            onSomewhereElse = onSomewhereElse,
            onNotTakingMetro = onNotTakingMetro,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
                .pointerInput(Unit) { detectTapGestures { } },
        )
    }
}

@Composable
fun StationCard(
    station: MetroStation,
    suggestion: PresetRoute?,
    suggestedRoute: MetroRoute?,
    onStartSuggestion: () -> Unit,
    onSomewhereElse: () -> Unit,
    onNotTakingMetro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(stringResource(R.string.station_card_label), style = MaterialTheme.typography.labelLarge, color = colors.primary)
            Spacer(Modifier.height(4.dp))
            Text(station.name, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                station.lines.forEach { LineChip(it) }
            }
            Spacer(Modifier.height(20.dp))
            if (suggestion != null && suggestedRoute != null) {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.primaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            stringResource(R.string.station_card_question, suggestedRoute.to.name),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            suggestion.name + " · " +
                                stringResource(R.string.route_from_to, suggestedRoute.from.name, suggestedRoute.to.name) +
                                " · " + routeSummary(suggestedRoute),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onStartSuggestion, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.station_card_yes))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            OutlinedButton(onClick = onSomewhereElse, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.station_card_somewhere_else))
            }
            TextButton(onClick = onNotTakingMetro, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.station_card_not_taking))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StationCardPreview() {
    MaterialTheme {
        StationCard(
            station = MetroStations.require("miyapur"),
            suggestion = PresetRoute("1", "Work", "miyapur", "hitec-city", LocalTime.of(9, 0)),
            suggestedRoute = RoutePlanner.plan("miyapur", "hitec-city"),
            onStartSuggestion = {},
            onSomewhereElse = {},
            onNotTakingMetro = {},
        )
    }
}
