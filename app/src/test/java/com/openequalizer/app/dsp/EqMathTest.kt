package com.openequalizer.app.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqMathTest {

    @Test
    fun `flat bands with zero macros remain zero`() {
        val gains = EqMath.computeEffectiveBandGains(
            bandsDb = List(10) { 0f },
            bassBoost = 0f,
            clarity = 0f,
            preampDb = 0f
        )
        assertEquals(10, gains.size)
        gains.forEach { assertEquals(0f, it, 0.001f) }
    }

    @Test
    fun `bass boost and clarity shape expected ends of spectrum`() {
        val gains = EqMath.computeEffectiveBandGains(
            bandsDb = List(10) { 0f },
            bassBoost = 1.0f,
            clarity = 1.0f,
            preampDb = 0f
        )
        // 31Hz should be boosted by +6 dB, 500Hz untouched, 8kHz boosted by +5 dB
        assertEquals(6.0f, gains[0], 0.001f)
        assertEquals(0.0f, gains[4], 0.001f)
        assertEquals(5.0f, gains[8], 0.001f)
    }

    @Test
    fun `effective gains clamp safely within dsp bounds`() {
        val gains = EqMath.computeEffectiveBandGains(
            bandsDb = List(10) { 12f },
            bassBoost = 1.0f,
            clarity = 1.0f,
            preampDb = 12f
        )
        gains.forEach {
            assertTrue(it <= EqMath.MAX_EFFECTIVE_DB)
            assertTrue(it >= EqMath.MIN_EFFECTIVE_DB)
        }
    }

    @Test
    fun `mbc parameters scale monotonically with dynamic boost`() {
        val (pre0, post0, ratio0) = EqMath.computeMbcParams(0f)
        val (pre1, post1, ratio1) = EqMath.computeMbcParams(1f)
        assertTrue(pre1 > pre0)
        assertTrue(post1 > post0)
        assertTrue(ratio1 > ratio0)
    }
}
