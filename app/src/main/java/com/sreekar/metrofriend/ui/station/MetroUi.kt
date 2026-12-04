package com.sreekar.metrofriend.ui.station

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.GuideStep
import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.TransferKey
import com.sreekar.metrofriend.stations.transferAfter
import com.sreekar.metrofriend.ui.guide.GuideStepsList
import java.io.File

@Composable
fun LineChip(line: MetroLine) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LineDot(line)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(line.nameRes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
fun LineDot(line: MetroLine, size: Int = 10) {
    Box(Modifier.size(size.dp).background(Color(line.color), CircleShape))
}

@Composable
fun StationLineDots(station: MetroStation) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        station.lines.forEach { LineDot(it) }
    }
}

@Composable
fun routeSummary(route: MetroRoute): String {
    val stops = pluralStringResource(R.plurals.stops_count, route.stops, route.stops)
    return if (route.transfers == 0) {
        stringResource(R.string.route_summary_direct, stops)
    } else {
        stringResource(R.string.route_summary_changes, stops, pluralStringResource(R.plurals.changes_count, route.transfers, route.transfers))
    }
}

@Composable
fun RoutePreview(
    route: MetroRoute,
    modifier: Modifier = Modifier,
    guides: Map<String, List<GuideStep>> = emptyMap(),
    photoFile: (String) -> File = { File(it) },
    onEditGuide: ((TransferKey) -> Unit)? = null,
) {
    Column(modifier) {
        route.legs.forEachIndexed { index, leg ->
            if (index > 0) {
                Text(
                    stringResource(R.string.route_change_at, leg.from.name),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
                route.transferAfter(index - 1)?.let { key ->
                    val steps = guides[key.id].orEmpty()
                    if (steps.isNotEmpty()) {
                        GuideStepsList(steps, photoFile, Modifier.padding(vertical = 8.dp))
                    }
                    if (onEditGuide != null) {
                        TextButton(onClick = { onEditGuide(key) }) {
                            Text(stringResource(if (steps.isEmpty()) R.string.guide_add_steps else R.string.guide_edit_steps))
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            Row(Modifier.height(IntrinsicSize.Min)) {
                Box(
                    Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(Color(leg.line.color), RoundedCornerShape(3.dp)),
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(
                        stringResource(R.string.route_leg_board, stringResource(leg.line.nameRes), leg.towards.name),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        stringResource(R.string.route_leg_ride, leg.from.name, leg.to.name),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        pluralStringResource(R.plurals.stops_count, leg.stops, leg.stops),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
