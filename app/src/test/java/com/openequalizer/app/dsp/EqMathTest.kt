package com.openequalizer.app.dsp

import org.junit.Assert.assertEquals
import org.junit.Test

class EqMathTest {

    @Test
    fun `normalizeBands clamps out-of-range values cleanly`() {
        val input = listOf(20f, -20f, 3.5f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val result = EqMath.normalizeBands(input)
        assertEquals(10, result.size)
        assertEquals(12f, result[0], 0.001f)
        assertEquals(-12f, result[1], 0.001f)
        assertEquals(3.5f, result[2], 0.001f)
    }

    @Test
    fun `auto headroom subtracts max positive boost to prevent clipping`() {
        val bands = listOf(6f, 3f, 0f, -2f, 0f, 0f, 0f, 0f, 2f, 4f)
        val inputGain = EqMath.computeInputGainDb(
            bandsDb = bands,
            preampDb = 0f,
            autoHeadroom = true
        )
        assertEquals(-6f, inputGain, 0.001f)
    }

    @Test
    fun `auto headroom does not boost when all bands are negative or zero`() {
        val bands = listOf(-4f, -2f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val inputGain = EqMath.computeInputGainDb(
            bandsDb = bands,
            preampDb = 0f,
            autoHeadroom = true
        )
        assertEquals(0f, inputGain, 0.001f)
    }

    @Test
    fun `manual preamp applies directly when auto headroom is off`() {
        val bands = listOf(6f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val inputGain = EqMath.computeInputGainDb(
            bandsDb = bands,
            preampDb = -3f,
            autoHeadroom = false
        )
        assertEquals(-3f, inputGain, 0.001f)
    }
}
