package com.openequalizer.app.dsp

import android.media.audiofx.DynamicsProcessing
import com.openequalizer.app.model.EqState

/**
 * Clean, distortion-free 10-band DSP engine using Android DynamicsProcessing.
 * Uses only Pre-EQ (10 bands), automatic negative input gain (headroom), and a
 * transparent safety limiter — no aggressive multiband compression.
 */
class DynamicsDspEngine {

    private val effects = mutableMapOf<Int, DynamicsProcessing>()
    private val knownSessions = mutableSetOf(0)

    var lastError: String? = null
        private set

    fun addSession(sessionId: Int, state: EqState) {
        if (sessionId < 0) return
        knownSessions.add(sessionId)
        if (state.enabled) {
            ensureEffect(sessionId, state)
        }
    }

    fun removeSession(sessionId: Int) {
        if (sessionId == 0) return
        knownSessions.remove(sessionId)
        effects.remove(sessionId)?.releaseSafely()
    }

    fun applyState(state: EqState) {
        lastError = null
        if (!state.enabled) {
            effects.values.forEach { it.setEnabledSafely(false) }
            return
        }

        knownSessions.toList().forEach { sessionId ->
            ensureEffect(sessionId, state)
        }
    }

    fun attachedSessionCount(): Int = effects.count { (_, fx) ->
        runCatching { fx.enabled }.getOrDefault(false)
    }

    fun releaseAll() {
        effects.values.forEach { it.releaseSafely() }
        effects.clear()
    }

    private fun ensureEffect(sessionId: Int, state: EqState) {
        val existing = effects[sessionId]
        if (existing == null) {
            val created = runCatching {
                DynamicsProcessing(0, sessionId, buildConfig())
            }.onFailure { err ->
                if (sessionId == 0) {
                    lastError = "DSP: ${err.message ?: err.javaClass.simpleName}"
                }
            }.getOrNull() ?: return

            effects[sessionId] = created
            updateEffectParams(created, state)
        } else {
            updateEffectParams(existing, state)
        }
    }

    private fun buildConfig(): DynamicsProcessing.Config {
        return DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2, // stereo
            true,
            EqMath.BAND_COUNT,
            false, // MBC disabled for clean, artifact-free audio
            0,
            false,
            0,
            true // Transparent safety limiter
        ).build()
    }

    private fun updateEffectParams(dp: DynamicsProcessing, state: EqState) {
        runCatching {
            val gains = EqMath.normalizeBands(state.bandsDb)
            val inputGainDb = EqMath.computeInputGainDb(
                bandsDb = gains,
                preampDb = state.preampDb,
                autoHeadroom = state.autoHeadroom
            )

            // Apply automatic headroom + preamp before EQ to prevent digital clipping
            dp.setInputGainAllChannelsTo(inputGainDb)

            // 10-band Pre-EQ with proper upper cutoff frequencies
            val eq = DynamicsProcessing.Eq(true, true, EqMath.BAND_COUNT)
            for (i in 0 until EqMath.BAND_COUNT) {
                val band = DynamicsProcessing.EqBand(
                    true,
                    EqMath.BAND_CUTOFF_FREQUENCIES_HZ[i],
                    gains[i]
                )
                eq.setBand(i, band)
            }
            dp.setPreEqAllChannelsTo(eq)

            // Gentle transparent safety limiter (only catches stray peaks above -0.5 dBFS)
            val limiter = DynamicsProcessing.Limiter(
                true,
                true,
                0,
                5f,     // attackTime ms
                100f,   // releaseTime ms
                4f,     // gentle ratio
                -0.5f,  // threshold dB
                0f      // postGain dB
            )
            dp.setLimiterAllChannelsTo(limiter)

            dp.enabled = state.enabled
        }.onFailure { err ->
            lastError = "Error DSP: ${err.message ?: err.javaClass.simpleName}"
        }
    }

    private fun DynamicsProcessing.setEnabledSafely(enabled: Boolean) {
        runCatching { this.enabled = enabled }
    }

    private fun DynamicsProcessing.releaseSafely() {
        runCatching {
            this.enabled = false
            this.release()
        }
    }
}
