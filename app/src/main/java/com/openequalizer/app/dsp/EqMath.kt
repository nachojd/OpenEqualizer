package com.openequalizer.app.dsp

object EqMath {
    const val BAND_COUNT = 10
    const val MIN_BAND_DB = -12f
    const val MAX_BAND_DB = 12f
    const val MIN_EFFECTIVE_DB = -15f
    const val MAX_EFFECTIVE_DB = 15f

    val BAND_FREQUENCIES_HZ = listOf(
        31f, 62f, 125f, 250f, 500f,
        1000f, 2000f, 4000f, 8000f, 16000f
    )

    val BAND_LABELS = listOf(
        "31", "62", "125", "250", "500",
        "1K", "2K", "4K", "8K", "16K"
    )

    private val BASS_WEIGHTS = listOf(
        6.0f, 4.5f, 2.0f, 0.5f, 0f,
        0f, 0f, 0f, 0f, 0f
    )

    private val CLARITY_WEIGHTS = listOf(
        0f, 0f, 0f, 0f, 0f,
        0.5f, 2.0f, 3.5f, 5.0f, 4.5f
    )

    fun clampBandDb(value: Float): Float = value.coerceIn(MIN_BAND_DB, MAX_BAND_DB)

    fun clampUnit(value: Float): Float = value.coerceIn(0f, 1f)

    /**
     * Combines the 10-band graphic EQ with FxSound-inspired Bass Boost,
     * Clarity (high-mid/treble presence), and master preamp gain.
     */
    fun computeEffectiveBandGains(
        bandsDb: List<Float>,
        bassBoost: Float,
        clarity: Float,
        preampDb: Float
    ): List<Float> {
        val bass = clampUnit(bassBoost)
        val clr = clampUnit(clarity)
        val preamp = clampBandDb(preampDb)

        return List(BAND_COUNT) { index ->
            val base = bandsDb.getOrElse(index) { 0f }
            val bassAdd = BASS_WEIGHTS[index] * bass
            val clarityAdd = CLARITY_WEIGHTS[index] * clr
            (base + bassAdd + clarityAdd + preamp).coerceIn(MIN_EFFECTIVE_DB, MAX_EFFECTIVE_DB)
        }
    }

    /**
     * Returns (preGainDb, postGainDb, ratio) for the 3-band multiband compressor
     * to emulate FxSound's Dynamic Boost punch without harsh clipping.
     */
    fun computeMbcParams(dynamicBoost: Float): Triple<Float, Float, Float> {
        val dyn = clampUnit(dynamicBoost)
        val preGain = dyn * 3.0f
        val postGain = dyn * 2.5f
        val ratio = 1.0f + dyn * 2.5f
        return Triple(preGain, postGain, ratio)
    }
}
