package com.sreekar.metrodost.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime

class LocalPresetRouteRepository(context: Context) : PresetRouteRepository {
    private val prefs = context.getSharedPreferences("preset_routes", Context.MODE_PRIVATE)
    private val _presets = MutableStateFlow(load())
    override val presets: StateFlow<List<PresetRoute>> = _presets.asStateFlow()

    override fun save(preset: PresetRoute) {
        val updated = _presets.value.filterNot { it.id == preset.id } + preset
        persist(updated.sortedBy { it.departure })
    }

    override fun delete(id: String) {
        persist(_presets.value.filterNot { it.id == id })
    }

    private fun persist(list: List<PresetRoute>) {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("from", it.fromStationId)
                    .put("to", it.toStationId)
                    .put("departure", it.departure.toString()),
            )
        }
        prefs.edit { putString(KEY, array.toString()) }
        _presets.value = list
    }

    private fun load(): List<PresetRoute> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                PresetRoute(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    fromStationId = o.getString("from"),
                    toStationId = o.getString("to"),
                    departure = LocalTime.parse(o.getString("departure")),
                )
            }
        }.getOrDefault(emptyList())
    }

    private companion object { const val KEY = "presets" }
}
