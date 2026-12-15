package com.sreekar.metrofriend.ui.station

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.PresetRoute

@Composable
fun StationCardOverlay(
    suggestion: PresetRoute?,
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
            suggestion = suggestion,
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
    suggestion: PresetRoute?,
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
        Column(
            Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (suggestion != null) {
                Button(onClick = onStartSuggestion, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.station_card_going_to, suggestion.name))
                }
            }
            OutlinedButton(onClick = onSomewhereElse, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.station_card_going_somewhere_else))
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
            suggestion = PresetRoute("1", "Work", "chaitanyapuri", "durgam-cheruvu"),
            onStartSuggestion = {},
            onSomewhereElse = {},
            onNotTakingMetro = {},
        )
    }
}
