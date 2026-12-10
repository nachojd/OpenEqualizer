package com.openequalizer.app.data

import android.content.Context
import com.openequalizer.app.dsp.EqMath
import com.openequalizer.app.model.EqState
import org.json.JSONArray
import org.json.JSONObject

class PresetRepository(context: Context) {

    private val prefs = context.getSharedPreferences("openequalizer_v2_prefs", Context.MODE_PRIVATE)

    fun saveState(state: EqState) {
        val json = JSONObject().apply {
            put("enabled", state.enabled)
            put("bandsDb", JSONArray(state.bandsDb.map { it.toDouble() }))
            put("preampDb", state.preampDb.toDouble())
            put("autoHeadroom", state.autoHeadroom)
        }
        prefs.edit().putString(KEY_EQ_STATE, json.toString()).apply()
    }

    fun loadState(): EqState {
        val raw = prefs.getString(KEY_EQ_STATE, null) ?: return EqState()
        return runCatching {
            val obj = JSONObject(raw)
            val bandsArr = obj.optJSONArray("bandsDb")
            val bands = List(EqMath.BAND_COUNT) { i ->
                if (bandsArr != null && i < bandsArr.length()) {
                    EqMath.clampBandDb(bandsArr.getDouble(i).toFloat())
                } else {
                    0f
                }
            }
            EqState(
                enabled = obj.optBoolean("enabled", true),
                bandsDb = bands,
                preampDb = EqMath.clampPreampDb(obj.optDouble("preampDb", 0.0).toFloat()),
                autoHeadroom = obj.optBoolean("autoHeadroom", true)
            )
        }.getOrDefault(EqState())
    }

    companion object {
        private const val KEY_EQ_STATE = "eq_state_v2"
    }
}
