package com.sreekar.locationtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sreekar.locationtracker.data.AuthRepository
import com.sreekar.locationtracker.data.ItemRepository
import com.sreekar.locationtracker.data.ThemeMode
import com.sreekar.locationtracker.ui.auth.SignInScreen
import com.sreekar.locationtracker.ui.items.ItemsScreen
import com.sreekar.locationtracker.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as App

        setContent {
            val themeMode by app.themeRepository.mode.collectAsStateWithLifecycle()
            AppTheme(themeMode) {
                Surface(Modifier.fillMaxSize()) {
                    val auth = app.authRepository
                    val items = app.itemRepository
                    if (auth == null || items == null) {
                        NotConfigured()
                    } else {
                        Root(
                            auth = auth,
                            items = items,
                            themeMode = themeMode,
                            onToggleTheme = { app.themeRepository.set(themeMode.next()) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Root(
    auth: AuthRepository,
    items: ItemRepository,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    val user by auth.observeUser().collectAsStateWithLifecycle(initialValue = null)
    val current = user
    if (current == null) {
        SignInScreen(auth)
    } else {
        ItemsScreen(
            user = current,
            auth = auth,
            repository = items,
            themeMode = themeMode,
            onToggleTheme = onToggleTheme,
        )
    }
}

@Composable
private fun NotConfigured() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text("Firebase is not configured.\nAdd app/google-services.json and rebuild (see SETUP.md).")
    }
}
