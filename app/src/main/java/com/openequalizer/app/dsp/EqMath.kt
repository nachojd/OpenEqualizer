package com.openequalizer.app.dsp

object EqMath {
    const val BAND_COUNT = 10
    const val MIN_BAND_DB = -12f
    const val MAX_BAND_DB = 12f
    const val MIN_PREAMP_DB = -12f
    const val MAX_PREAMP_DB = 6f

    /**
     * Upper cutoff frequencies (geometric midpoints between standard 10-band centers:
     * 31, 62, 125, 250, 500, 1k, 2k, 4k, 8k, 16k Hz) as required by Android DynamicsProcessing.EqBand.
     */
    val BAND_CUTOFF_FREQUENCIES_HZ = listOf(
        44f, 88f, 177f, 354f, 707f,
        1414f, 2828f, 5657f, 11314f, 20000f
    )

    val BAND_LABELS = listOf(
        "31", "62", "125", "250", "500",
        "1K", "2K", "4K", "8K", "16K"
    )

    fun clampBandDb(value: Float): Float = value.coerceIn(MIN_BAND_DB, MAX_BAND_DB)

    fun clampPreampDb(value: Float): Float = value.coerceIn(MIN_PREAMP_DB, MAX_PREAMP_DB)

    /**
     * Returns clean clamped band gains (-12..+12 dB).
     */
    fun normalizeBands(bandsDb: List<Float>): List<Float> {
        return List(BAND_COUNT) { idx ->
            clampBandDb(bandsDb.getOrElse(idx) { 0f })
        }
    }

    /**
     * Computes input gain in dB to prevent digital clipping on 0 dBFS mastered audio.
     * When autoHeadroom is enabled, subtracts the highest positive band boost so the
     * loudest boosted frequency never exceeds 0 dBFS (plus any manual preamp offset).
     */
    fun computeInputGainDb(
        bandsDb: List<Float>,
        preampDb: Float,
        autoHeadroom: Boolean
    ): Float {
        val safePreamp = clampPreampDb(preampDb)
        val maxBoost = if (autoHeadroom) {
            normalizeBands(bandsDb).maxOrNull()?.coerceAtLeast(0f) ?: 0f
        } else {
            0f
        }
        return (safePreamp - maxBoost).coerceIn(-18f, 6f)
    }
}
