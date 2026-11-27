package com.sreekar.metrodost.ui.setup

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sreekar.metrodost.R
import com.sreekar.metrodost.dictation.DictationSetup

@Composable
fun SetupScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    var micGranted by remember { mutableStateOf(DictationSetup.hasMicrophonePermission(context)) }
    var micDenied by remember { mutableStateOf(false) }
    var bubbleEnabled by remember { mutableStateOf(DictationSetup.isBubbleEnabled(context)) }
    var showDisclosure by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        micGranted = DictationSetup.hasMicrophonePermission(context)
        bubbleEnabled = DictationSetup.isBubbleEnabled(context)
        onPauseOrDispose { }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        micDenied = !granted
    }

    SetupContent(
        micGranted = micGranted,
        micDenied = micDenied,
        bubbleEnabled = bubbleEnabled,
        onAllowMic = {
            if (micDenied) context.startActivity(DictationSetup.appSettingsIntent(context))
            else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onEnableBubble = { showDisclosure = true },
        onFinish = onFinish,
    )

    if (showDisclosure) {
        AccessibilityDisclosure(
            onAgree = {
                showDisclosure = false
                context.startActivity(DictationSetup.accessibilitySettingsIntent())
            },
            onDecline = { showDisclosure = false },
        )
    }
}

@Composable
fun SetupContent(
    micGranted: Boolean,
    micDenied: Boolean,
    bubbleEnabled: Boolean,
    onAllowMic: () -> Unit,
    onEnableBubble: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.setup_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.setup_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            SetupStep(
                number = 1,
                title = stringResource(R.string.setup_mic_title),
                body = stringResource(R.string.setup_mic_body),
                done = micGranted,
                actionLabel = stringResource(if (micDenied) R.string.setup_mic_settings else R.string.setup_mic_action),
                onAction = onAllowMic,
            )
            Spacer(Modifier.height(12.dp))
            SetupStep(
                number = 2,
                title = stringResource(R.string.setup_bubble_title),
                body = stringResource(R.string.setup_bubble_body),
                done = bubbleEnabled,
                actionLabel = stringResource(R.string.setup_bubble_action),
                onAction = onEnableBubble,
            )
        }
        val ready = micGranted && bubbleEnabled
        Button(onClick = onFinish, enabled = ready, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.setup_continue))
        }
        if (!ready) {
            TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.setup_later))
            }
        }
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    body: String,
    done: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Surface(
                shape = CircleShape,
                color = if (done) colors.primary else colors.secondaryContainer,
                modifier = Modifier.size(32.dp),
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    if (done) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.setup_done), tint = colors.onPrimary)
                    } else {
                        Text(number.toString(), color = colors.onSecondaryContainer, textAlign = TextAlign.Center)
                    }
                }
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (!done) {
                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(onClick = onAction) { Text(actionLabel) }
                }
            }
        }
    }
}

@Composable
private fun AccessibilityDisclosure(onAgree: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.disclosure_title)) },
        text = { Text(stringResource(R.string.disclosure_body)) },
        confirmButton = { TextButton(onClick = onAgree) { Text(stringResource(R.string.disclosure_agree)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.disclosure_decline)) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun SetupContentPreview() {
    MaterialTheme {
        SetupContent(
            micGranted = true,
            micDenied = false,
            bubbleEnabled = false,
            onAllowMic = {},
            onEnableBubble = {},
            onFinish = {},
        )
    }
}
