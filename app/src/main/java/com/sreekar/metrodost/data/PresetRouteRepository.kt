package com.sreekar.metrodost.data

import kotlinx.coroutines.flow.StateFlow

interface PresetRouteRepository {
    val presets: StateFlow<List<PresetRoute>>
    fun save(preset: PresetRoute)
    fun delete(id: String)
}
