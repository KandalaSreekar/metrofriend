package com.sreekar.metrodost.ui.log

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sreekar.metrodost.R
import com.sreekar.metrodost.data.EventLog
import com.sreekar.metrodost.data.LogEntry
import com.sreekar.metrodost.stations.MetroHours
import com.sreekar.metrodost.tracking.TrackingPermissions
import java.time.Instant
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(MetroHours.ZONE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripLogScreen(log: EventLog, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val entries by log.entries.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.log_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    TextButton(onClick = { copy(context, entries) }, enabled = entries.isNotEmpty()) {
                        Text(stringResource(R.string.log_copy))
                    }
                    TextButton(onClick = log::clear, enabled = entries.isNotEmpty()) {
                        Text(stringResource(R.string.log_clear))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (entries.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.log_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            items(entries.asReversed(), key = { "${it.timeMillis}-${it.kind}-${it.message.hashCode()}" }) { entry ->
                ListItem(
                    overlineContent = {
                        Text(
                            "${TIME.format(Instant.ofEpochMilli(entry.timeMillis))} · ${entry.kind}",
                            fontWeight = FontWeight.SemiBold,
                            color = if (entry.kind == "ERROR") MaterialTheme.colorScheme.error else Color.Unspecified,
                        )
                    },
                    headlineContent = { Text(entry.message, style = MaterialTheme.typography.bodyMedium) },
                )
                HorizontalDivider()
            }
        }
    }
}

private fun copy(context: Context, entries: List<LogEntry>) {
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    val header = buildString {
        appendLine("MetroDost ${version.orEmpty()} on ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")
        appendLine(
            "Battery use: " + if (TrackingPermissions.ignoresBatteryOptimizations(context)) "unrestricted" else "limited",
        )
    }
    val body = entries.joinToString("\n") { "${TIME.format(Instant.ofEpochMilli(it.timeMillis))} ${it.kind} ${it.message}" }
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("MetroDost trip log", header + body))
    Toast.makeText(context, R.string.log_copied, Toast.LENGTH_SHORT).show()
}
