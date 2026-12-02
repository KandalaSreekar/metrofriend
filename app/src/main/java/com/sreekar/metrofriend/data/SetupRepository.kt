package com.sreekar.metrofriend.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SetupRepository(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _done = MutableStateFlow(prefs.getBoolean(KEY, false))
    val done: StateFlow<Boolean> = _done.asStateFlow()

    fun markDone() {
        prefs.edit { putBoolean(KEY, true) }
        _done.value = true
    }

    private companion object { const val KEY = "first_time_setup_done" }
}
