package com.sreekar.metrofriend.ui.guide

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.GuideStep
import com.sreekar.metrofriend.data.TransferGuideRepository
import com.sreekar.metrofriend.stations.TransferKey
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private data class StepDraft(val stepId: String?, val text: String, val photo: String?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideEditorScreen(key: TransferKey, repository: TransferGuideRepository, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val all by repository.guides.collectAsStateWithLifecycle()
    val steps = all[key.id].orEmpty()
    var draft by remember { mutableStateOf<StepDraft?>(null) }
    var capturePath by rememberSaveable { mutableStateOf<String?>(null) }
    var captureFor by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingText by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<GuideStep?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun save(updated: List<GuideStep>) = repository.save(key, updated)

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val path = capturePath ?: return@rememberLauncherForActivityResult
        val target = captureFor
        capturePath = null
        captureFor = null
        val file = File(path)
        if (!taken) {
            file.delete()
            return@rememberLauncherForActivityResult
        }
        saving = true
        scope.launch {
            val name = repository.storePhoto(file)
            saving = false
            if (name == null) {
                Toast.makeText(context, R.string.guide_photo_failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val existing = steps.firstOrNull { it.id == target }
            draft = if (existing != null) StepDraft(existing.id, existing.text, name) else StepDraft(null, pendingText, name)
            pendingText = ""
        }
    }

    fun takePhoto(forStepId: String?) {
        val file = repository.newCaptureFile()
        capturePath = file.path
        captureFor = forStepId
        try {
            camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.files", file))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.guide_no_camera, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.guide_title, key.station.name)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { exportGuides(context, repository) } }, enabled = all.isNotEmpty()) {
                        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.guide_export))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    stringResource(
                        R.string.guide_subtitle,
                        stringResource(key.fromLine.nameRes),
                        key.fromTowards.name,
                        stringResource(key.toLine.nameRes),
                        key.toTowards.name,
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.guide_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(steps, key = { _, step -> step.id }) { index, step ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            StepNumber(index + 1)
                            Text(step.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp).weight(1f))
                        }
                        step.photo?.let {
                            GuidePhoto(repository.photoFile(it), Modifier.padding(top = 12.dp).fillMaxWidth().aspectRatio(4f / 3f))
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { save(steps.moved(index, -1)) }, enabled = index > 0) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.guide_move_up))
                            }
                            IconButton(onClick = { save(steps.moved(index, 1)) }, enabled = index < steps.lastIndex) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.guide_move_down))
                            }
                            IconButton(onClick = { draft = StepDraft(step.id, step.text, step.photo) }) {
                                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.guide_edit_step))
                            }
                            IconButton(onClick = { deleting = step }) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.guide_delete_step))
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { takePhoto(null) }, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(if (saving) R.string.guide_saving_photo else R.string.guide_add_photo_step))
                    }
                    OutlinedButton(onClick = { draft = StepDraft(null, "", null) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.guide_add_text_step))
                    }
                }
            }
        }
    }

    draft?.let { current ->
        StepDialog(
            draft = current,
            photoFile = { repository.photoFile(it) },
            onRetake = { typed ->
                draft = null
                if (current.stepId == null) {
                    pendingText = typed
                    takePhoto(null)
                } else {
                    if (typed.isNotBlank()) save(steps.map { if (it.id == current.stepId) it.copy(text = typed.trim()) else it })
                    takePhoto(current.stepId)
                }
            },
            onRemovePhoto = { draft = current.copy(photo = null) },
            onDismiss = { draft = null },
            onSave = { text ->
                val step = GuideStep(current.stepId ?: UUID.randomUUID().toString(), text.trim(), current.photo)
                save(if (current.stepId == null) steps + step else steps.map { if (it.id == step.id) step else it })
                draft = null
            },
        )
    }

    deleting?.let { step ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.guide_delete_title)) },
            text = { Text(step.text) },
            confirmButton = {
                TextButton(onClick = {
                    save(steps.filterNot { it.id == step.id })
                    deleting = null
                }) { Text(stringResource(R.string.guide_delete_step)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun StepDialog(
    draft: StepDraft,
    photoFile: (String) -> File,
    onRetake: (String) -> Unit,
    onRemovePhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(draft) { mutableStateOf(draft.text) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (draft.stepId == null) R.string.guide_new_step else R.string.guide_edit_step)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                draft.photo?.let { GuidePhoto(photoFile(it), Modifier.fillMaxWidth().aspectRatio(4f / 3f), maxPx = 600) }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.guide_step_text)) },
                    placeholder = { Text(stringResource(R.string.guide_step_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { onRetake(text) }) {
                        Text(stringResource(if (draft.photo == null) R.string.guide_take_photo else R.string.guide_retake_photo))
                    }
                    if (draft.photo != null) {
                        TextButton(onClick = onRemovePhoto) { Text(stringResource(R.string.guide_remove_photo)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.guide_save_step)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun List<GuideStep>.moved(index: Int, by: Int): List<GuideStep> {
    val target = index + by
    if (target !in indices) return this
    return toMutableList().apply { add(target, removeAt(index)) }
}

private suspend fun exportGuides(context: Context, repository: TransferGuideRepository) {
    val zip = repository.export()
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", zip)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/zip")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, zip.name)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.guide_export)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.log_export_failed, Toast.LENGTH_SHORT).show()
    }
}
