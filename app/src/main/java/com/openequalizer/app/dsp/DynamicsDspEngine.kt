package com.openequalizer.app.dsp

import android.media.audiofx.DynamicsProcessing
import com.openequalizer.app.model.EqState

/**
 * Manages Android DynamicsProcessing instances across the global output mix (session 0)
 * and any player-specific audio sessions reported via AudioEffect broadcasts.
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
                val config = buildConfig()
                DynamicsProcessing(0, sessionId, config)
            }.onFailure { err ->
                if (sessionId == 0) {
                    lastError = "DSP sesión global: ${err.message ?: err.javaClass.simpleName}"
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
            2, // stereo channels
            true,
            EqMath.BAND_COUNT,
            true,
            3, // 3-band multiband compressor (Low, Mid, High)
            false,
            0,
            true // Limiter
        ).build()
    }

    private fun updateEffectParams(dp: DynamicsProcessing, state: EqState) {
        runCatching {
            val effectiveGains = EqMath.computeEffectiveBandGains(
                bandsDb = state.bandsDb,
                bassBoost = state.bassBoost,
                clarity = state.clarity,
                preampDb = state.preampDb
            )

            // 10-band Pre-EQ
            val eq = DynamicsProcessing.Eq(true, true, EqMath.BAND_COUNT)
            for (i in 0 until EqMath.BAND_COUNT) {
                val band = DynamicsProcessing.EqBand(
                    true,
                    EqMath.BAND_FREQUENCIES_HZ[i],
                    effectiveGains[i]
                )
                eq.setBand(i, band)
            }
            dp.setPreEqAllChannelsTo(eq)

            // 3-band Multiband Compressor (FxSound Dynamic Boost)
            val (preGain, postGain, ratio) = EqMath.computeMbcParams(state.dynamicBoost)
            val mbcActive = state.dynamicBoost > 0.02f
            val mbc = DynamicsProcessing.Mbc(true, mbcActive, 3)
            val cutoffs = listOf(250f, 3500f, 20000f)
            for (i in 0 until 3) {
                val band = DynamicsProcessing.MbcBand(
                    mbcActive,
                    cutoffs[i],
                    6f,      // attackTime ms
                    120f,    // releaseTime ms
                    ratio,   // ratio
                    -18f,    // threshold dB
                    4f,      // kneeWidth dB
                    -90f,    // noiseGateThreshold dB
                    1.0f,    // expanderRatio
                    preGain, // preGain dB
                    postGain // postGain dB
                )
                mbc.setBand(i, band)
            }
            dp.setMbcAllChannelsTo(mbc)

            // Soft Limiter to prevent clipping when boosting bass/treble
            val limiter = DynamicsProcessing.Limiter(
                true,
                state.limiterEnabled,
                0,
                1f,     // attackTime ms
                60f,    // releaseTime ms
                10f,    // ratio
                -1.0f,  // threshold dB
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
