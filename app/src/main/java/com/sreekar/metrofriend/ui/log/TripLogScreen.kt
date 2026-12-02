package com.sreekar.metrofriend.ui.log

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.EventLog
import com.sreekar.metrofriend.data.LogEntry
import com.sreekar.metrofriend.data.LogExport
import com.sreekar.metrofriend.stations.MetroHours
import com.sreekar.metrofriend.tracking.TrackingPermissions
import java.io.File
import java.time.Instant
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss").withZone(MetroHours.ZONE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripLogScreen(log: EventLog, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val entries by log.entries.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }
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
                    TextButton(onClick = { confirmClear = true }, enabled = entries.isNotEmpty()) {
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
            } else {
                item {
                    Button(
                        onClick = { export(context, entries) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.log_export))
                    }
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

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.log_clear_title)) },
            text = { Text(stringResource(R.string.log_clear_body)) },
            confirmButton = {
                TextButton(onClick = {
                    log.clear()
                    confirmClear = false
                }) { Text(stringResource(R.string.log_clear)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun header(context: Context): List<String> {
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    val battery = if (TrackingPermissions.ignoresBatteryOptimizations(context)) "unrestricted" else "limited"
    return listOf(
        "MetroFriend ${version.orEmpty()} on ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}",
        "Battery use: $battery",
    )
}

private fun copy(context: Context, entries: List<LogEntry>) {
    val text = LogExport.render(entries, header(context), System.currentTimeMillis(), MetroHours.ZONE)
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("MetroFriend trip log", text))
    Toast.makeText(context, R.string.log_copied, Toast.LENGTH_SHORT).show()
}

private fun export(context: Context, entries: List<LogEntry>) {
    val now = System.currentTimeMillis()
    val folder = File(context.cacheDir, "logs").apply { mkdirs() }
    folder.listFiles()?.forEach { it.delete() }
    val file = File(folder, LogExport.fileName(now, MetroHours.ZONE))
    file.writeText(LogExport.render(entries, header(context), now, MetroHours.ZONE))
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, file.name)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.log_export_chooser)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.log_export_failed, Toast.LENGTH_SHORT).show()
    }
}
