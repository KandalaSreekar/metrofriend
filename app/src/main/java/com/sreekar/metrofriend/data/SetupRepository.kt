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
    private val _introDone = MutableStateFlow(prefs.getBoolean(INTRO_KEY, false) || _done.value)
    val introDone: StateFlow<Boolean> = _introDone.asStateFlow()

    fun markDone() {
        prefs.edit { putBoolean(KEY, true) }
        _done.value = true
    }

    fun markIntroDone() {
        prefs.edit { putBoolean(INTRO_KEY, true) }
        _introDone.value = true
    }

    private companion object {
        const val KEY = "first_time_setup_done"
        const val INTRO_KEY = "onboarding_done"
    }
}
