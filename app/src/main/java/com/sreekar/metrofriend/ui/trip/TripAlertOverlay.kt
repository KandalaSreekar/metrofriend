package com.sreekar.metrofriend.ui.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.GuideStep
import com.sreekar.metrofriend.ui.guide.GuideStepsList
import java.io.File

@Composable
fun TripAlertOverlay(
    title: String,
    detail: String,
    onOk: () -> Unit,
    steps: List<GuideStep> = emptyList(),
    photoFile: (String) -> File = { File(it) },
    callNumber: String? = null,
    onCall: (String) -> Unit = {},
    onAddGuide: (() -> Unit)? = null,
    onNewRoute: (() -> Unit)? = null,
    onChangeDestination: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val offRoute = onNewRoute != null
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().systemBarsPadding().padding(24.dp),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
        ) {
            Column(Modifier.padding(28.dp)) {
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (offRoute) colors.errorContainer else colors.primary,
                        modifier = Modifier.size(72.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (offRoute) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = colors.onErrorContainer, modifier = Modifier.size(40.dp))
                            } else {
                                Icon(
                                    painterResource(R.drawable.ic_metro),
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(width = 28.dp, height = 38.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    val label = if (offRoute) R.string.trip_off_route_label else R.string.trip_alert_label
                    Text(stringResource(label), style = MaterialTheme.typography.labelLarge, color = if (offRoute) colors.error else colors.primary)
                    Spacer(Modifier.height(8.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        detail,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (steps.isNotEmpty()) {
                        Spacer(Modifier.height(20.dp))
                        GuideStepsList(steps, photoFile, Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(24.dp))
                if (callNumber != null) {
                    FilledTonalButton(onClick = { onCall(callNumber) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Icon(Icons.Filled.Call, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.trip_alert_call, callNumber), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (onNewRoute != null) {
                    Button(
                        onClick = onNewRoute,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                    ) {
                        Text(stringResource(R.string.trip_new_route), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (onChangeDestination != null) {
                    FilledTonalButton(onClick = onChangeDestination, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Text(stringResource(R.string.trip_change_destination), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (!offRoute) {
                    Button(onClick = onOk, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Text(stringResource(R.string.trip_alert_ok), style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    TextButton(onClick = onOk, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.trip_alert_ok))
                    }
                }
                if (onAddGuide != null) {
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = onAddGuide, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.guide_add_steps))
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun TripAlertOverlayPreview() {
    MaterialTheme {
        TripAlertOverlay("Next station: Ameerpet", "Change to the Blue Line towards Raidurg.", onOk = {})
    }
}
