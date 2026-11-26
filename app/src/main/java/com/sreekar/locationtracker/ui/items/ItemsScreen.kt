package com.sreekar.locationtracker.ui.items

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.sreekar.locationtracker.data.AuthRepository
import com.sreekar.locationtracker.data.Item
import com.sreekar.locationtracker.data.ItemRepository
import com.sreekar.locationtracker.data.ThemeMode
import com.sreekar.locationtracker.data.UserInfo
import kotlinx.coroutines.launch

/** null = closed, NEW = adding, otherwise editing that item. */
private sealed interface Editing { data object New : Editing; data class Existing(val item: Item) : Editing }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemsScreen(
    user: UserInfo,
    auth: AuthRepository,
    repository: ItemRepository,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    val vm: ItemsViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory { initializer { ItemsViewModel(repository) } },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Editing?>(null) }

    LaunchedEffect(error) {
        error?.let { snackbar.showSnackbar(it); vm.clearError() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My list") },
                actions = {
                    TextButton(onClick = onToggleTheme) {
                        Text(when (themeMode) {
                            ThemeMode.SYSTEM -> "Auto"
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.DARK -> "Dark"
                        })
                    }
                    TextButton(onClick = { scope.launch { auth.signOut() } }) { Text("Sign out") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = Editing.New }) {
                Icon(Icons.Filled.Add, contentDescription = "Add item")
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.items.isEmpty() -> Text("Nothing here yet. Tap + to add.", Modifier.align(Alignment.Center))
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(state.items, key = { it.id }) { item ->
                        ListItem(
                            modifier = Modifier.clickable { editing = Editing.Existing(item) },
                            leadingContent = { Checkbox(checked = item.done, onCheckedChange = { vm.toggle(item) }) },
                            headlineContent = {
                                Text(
                                    item.title,
                                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                                )
                            },
                            trailingContent = {
                                IconButton(onClick = { vm.delete(item) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                                }
                            },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    editing?.let { mode ->
        val existing = (mode as? Editing.Existing)?.item
        ItemDialog(
            initial = existing?.title.orEmpty(),
            title = if (existing == null) "New item" else "Edit item",
            onDismiss = { editing = null },
            onSave = { text ->
                if (existing == null) vm.add(text) else vm.rename(existing, text)
                editing = null
            },
        )
    }
}

@Composable
private fun ItemDialog(initial: String, title: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
        confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
