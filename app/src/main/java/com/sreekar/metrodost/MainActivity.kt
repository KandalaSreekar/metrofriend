package com.sreekar.metrodost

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
import com.sreekar.metrodost.data.AuthRepository
import com.sreekar.metrodost.data.ItemRepository
import com.sreekar.metrodost.data.SetupRepository
import com.sreekar.metrodost.data.ThemeMode
import com.sreekar.metrodost.tracking.StationTracker
import com.sreekar.metrodost.ui.auth.SignInScreen
import com.sreekar.metrodost.ui.items.ItemsScreen
import com.sreekar.metrodost.ui.setup.SetupScreen
import com.sreekar.metrodost.ui.theme.AppTheme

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
                            setup = app.setupRepository,
                            themeMode = themeMode,
                            onToggleTheme = { app.themeRepository.set(themeMode.next()) },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        StationTracker.sync(this)
    }

    companion object {
        const val EXTRA_STATION_ID = "com.sreekar.metrodost.extra.STATION_ID"
    }
}

@Composable
private fun Root(
    auth: AuthRepository,
    items: ItemRepository,
    setup: SetupRepository,
    themeMode: ThemeMode,
    onToggleTheme: () -> Unit,
) {
    val user by auth.observeUser().collectAsStateWithLifecycle(initialValue = null)
    val setupDone by setup.done.collectAsStateWithLifecycle()
    val current = user
    if (current == null) {
        SignInScreen(auth)
    } else if (!setupDone) {
        SetupScreen(onFinish = setup::markDone)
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
