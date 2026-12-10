package com.openequalizer.app.data

import android.content.Context
import com.openequalizer.app.model.EqPreset
import com.openequalizer.app.model.EqState
import com.openequalizer.app.model.OutputRoute
import org.json.JSONArray
import org.json.JSONObject

class PresetRepository(context: Context) {

    private val prefs = context.getSharedPreferences("openequalizer_prefs", Context.MODE_PRIVATE)

    val builtInPresets: List<EqPreset> = listOf(
        EqPreset(
            id = "fxsound_classic",
            name = "FxSound Classic",
            isBuiltIn = true,
            bandsDb = listOf(3.5f, 2.5f, 1.0f, -0.5f, -1.0f, 0.5f, 2.0f, 3.5f, 4.0f, 3.0f),
            bassBoost = 0.40f,
            clarity = 0.45f,
            dynamicBoost = 0.45f,
            preampDb = 0f
        ),
        EqPreset(
            id = "auto_bluetooth",
            name = "Auto Bluetooth",
            isBuiltIn = true,
            bandsDb = listOf(4.0f, 3.0f, 1.5f, -1.0f, 0.0f, 1.5f, 3.0f, 3.5f, 2.5f, 2.0f),
            bassBoost = 0.50f,
            clarity = 0.40f,
            dynamicBoost = 0.55f,
            preampDb = 0f
        ),
        EqPreset(
            id = "headphones_studio",
            name = "Auriculares Studio",
            isBuiltIn = true,
            bandsDb = listOf(2.0f, 1.5f, 0.5f, 0.0f, 0.0f, 0.5f, 1.5f, 2.5f, 3.5f, 3.0f),
            bassBoost = 0.25f,
            clarity = 0.35f,
            dynamicBoost = 0.30f,
            preampDb = 0f
        ),
        EqPreset(
            id = "bass_boost",
            name = "Bass Boost",
            isBuiltIn = true,
            bandsDb = listOf(6.5f, 5.5f, 3.5f, 1.0f, -0.5f, 0.0f, 1.0f, 2.0f, 2.5f, 2.0f),
            bassBoost = 0.75f,
            clarity = 0.25f,
            dynamicBoost = 0.50f,
            preampDb = -1.5f
        ),
        EqPreset(
            id = "vocal_podcast",
            name = "Vocal & Podcast",
            isBuiltIn = true,
            bandsDb = listOf(-4.0f, -3.0f, -1.5f, 0.5f, 2.5f, 3.5f, 3.0f, 2.0f, 1.0f, 0.0f),
            bassBoost = 0.0f,
            clarity = 0.50f,
            dynamicBoost = 0.35f,
            preampDb = 0f
        ),
        EqPreset(
            id = "rock_metal",
            name = "Rock / Metal",
            isBuiltIn = true,
            bandsDb = listOf(4.0f, 3.0f, 1.5f, -1.5f, -2.0f, 0.5f, 2.5f, 4.0f, 4.5f, 3.5f),
            bassBoost = 0.35f,
            clarity = 0.40f,
            dynamicBoost = 0.45f,
            preampDb = 0f
        ),
        EqPreset(
            id = "electronic_edm",
            name = "Electrónica / EDM",
            isBuiltIn = true,
            bandsDb = listOf(5.5f, 4.5f, 2.0f, -1.0f, -1.5f, 0.5f, 2.0f, 3.5f, 5.0f, 4.5f),
            bassBoost = 0.65f,
            clarity = 0.45f,
            dynamicBoost = 0.55f,
            preampDb = -1.0f
        ),
        EqPreset(
            id = "flat",
            name = "Plano (Flat)",
            isBuiltIn = true,
            bandsDb = List(10) { 0f },
            bassBoost = 0f,
            clarity = 0f,
            dynamicBoost = 0f,
            preampDb = 0f
        )
    )

    fun getAllPresets(): List<EqPreset> = builtInPresets + loadCustomPresets()

    fun saveCustomPreset(preset: EqPreset) {
        val current = loadCustomPresets().filterNot { it.id == preset.id }.toMutableList()
        current.add(preset.copy(isBuiltIn = false))
        val array = JSONArray()
        current.forEach { p ->
            array.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("bandsDb", JSONArray(p.bandsDb.map { it.toDouble() }))
                put("bassBoost", p.bassBoost.toDouble())
                put("clarity", p.clarity.toDouble())
                put("dynamicBoost", p.dynamicBoost.toDouble())
                put("preampDb", p.preampDb.toDouble())
            })
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS, array.toString()).apply()
    }

    fun deleteCustomPreset(id: String) {
        val current = loadCustomPresets().filterNot { it.id == id }
        val array = JSONArray()
        current.forEach { p ->
            array.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("bandsDb", JSONArray(p.bandsDb.map { it.toDouble() }))
                put("bassBoost", p.bassBoost.toDouble())
                put("clarity", p.clarity.toDouble())
                put("dynamicBoost", p.dynamicBoost.toDouble())
                put("preampDb", p.preampDb.toDouble())
            })
        }
        prefs.edit().putString(KEY_CUSTOM_PRESETS, array.toString()).apply()
    }

    private fun loadCustomPresets(): List<EqPreset> {
        val raw = prefs.getString(KEY_CUSTOM_PRESETS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx ->
                val obj = array.getJSONObject(idx)
                val bandsArr = obj.getJSONArray("bandsDb")
                val bands = List(10) { i ->
                    if (i < bandsArr.length()) bandsArr.getDouble(i).toFloat() else 0f
                }
                EqPreset(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    isBuiltIn = false,
                    bandsDb = bands,
                    bassBoost = obj.optDouble("bassBoost", 0.0).toFloat(),
                    clarity = obj.optDouble("clarity", 0.0).toFloat(),
                    dynamicBoost = obj.optDouble("dynamicBoost", 0.0).toFloat(),
                    preampDb = obj.optDouble("preampDb", 0.0).toFloat()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveState(state: EqState) {
        val routeMap = JSONObject().apply {
            state.routePresets.forEach { (route, presetId) ->
                put(route.name, presetId)
            }
        }
        val json = JSONObject().apply {
            put("enabled", state.enabled)
            put("bandsDb", JSONArray(state.bandsDb.map { it.toDouble() }))
            put("bassBoost", state.bassBoost.toDouble())
            put("clarity", state.clarity.toDouble())
            put("dynamicBoost", state.dynamicBoost.toDouble())
            put("preampDb", state.preampDb.toDouble())
            put("limiterEnabled", state.limiterEnabled)
            put("activePresetId", state.activePresetId)
            put("autoSwitchByDevice", state.autoSwitchByDevice)
            put("routePresets", routeMap)
        }
        prefs.edit().putString(KEY_EQ_STATE, json.toString()).apply()
    }

    fun loadState(): EqState {
        val raw = prefs.getString(KEY_EQ_STATE, null)
        if (raw == null) {
            val defaultPreset = builtInPresets.first()
            return EqState(
                bandsDb = defaultPreset.bandsDb,
                bassBoost = defaultPreset.bassBoost,
                clarity = defaultPreset.clarity,
                dynamicBoost = defaultPreset.dynamicBoost,
                preampDb = defaultPreset.preampDb,
                activePresetId = defaultPreset.id
            )
        }
        return runCatching {
            val obj = JSONObject(raw)
            val bandsArr = obj.optJSONArray("bandsDb")
            val bands = List(10) { i ->
                if (bandsArr != null && i < bandsArr.length()) bandsArr.getDouble(i).toFloat() else 0f
            }
            val routesObj = obj.optJSONObject("routePresets")
            val routes = OutputRoute.entries.associateWith { route ->
                routesObj?.optString(route.name)?.takeIf { it.isNotBlank() }
                    ?: when (route) {
                        OutputRoute.BLUETOOTH -> "auto_bluetooth"
                        OutputRoute.HEADPHONES -> "headphones_studio"
                        OutputRoute.SPEAKER -> "fxsound_classic"
                    }
            }
            EqState(
                enabled = obj.optBoolean("enabled", true),
                bandsDb = bands,
                bassBoost = obj.optDouble("bassBoost", 0.35).toFloat(),
                clarity = obj.optDouble("clarity", 0.30).toFloat(),
                dynamicBoost = obj.optDouble("dynamicBoost", 0.40).toFloat(),
                preampDb = obj.optDouble("preampDb", 0.0).toFloat(),
                limiterEnabled = obj.optBoolean("limiterEnabled", true),
                activePresetId = obj.optString("activePresetId", "fxsound_classic"),
                autoSwitchByDevice = obj.optBoolean("autoSwitchByDevice", true),
                routePresets = routes
            )
        }.getOrDefault(EqState())
    }

    companion object {
        private const val KEY_CUSTOM_PRESETS = "custom_presets_json"
        private const val KEY_EQ_STATE = "eq_state_json"
    }
}
