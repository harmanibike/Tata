package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FractionArithmeticEngineTest {
    private val engine = FractionArithmeticEngine()

    @Test fun addsFractionsAndSimplifies() {
        val answer = engine.solve("1/2 + 1/3")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Hasil paling sederhana: ⅚ (5/6)"))
    }

    @Test fun subtractsFractions() {
        val answer = engine.solve("3/4 - 1/4")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Hasil paling sederhana: ½ (1/2)"))
    }

    @Test fun multipliesFractions() {
        val answer = engine.solve("2/3 × 3/4")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Hasil paling sederhana: ½ (1/2)"))
    }

    @Test fun dividesFractions() {
        val answer = engine.solve("1/2 ÷ 1/4")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Hasil paling sederhana: 2"))
    }

    @Test fun acceptsIndonesianOperationWords() {
        val answer = engine.solve("1/2 tambah 1/2")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Hasil paling sederhana: 1"))
    }

    @Test fun rejectsZeroDenominatorAndDivisionByZeroFraction() {
        assertTrue(engine.solve("1/0 + 1/2")!!.contains("Penyebut"))
        assertTrue(engine.solve("1/2 ÷ 0/3")!!.contains("membagi dengan pecahan bernilai nol"))
    }

    @Test fun ignoresNonFractionExpressions() {
        assertNull(engine.solve("2 + 3"))
    }
}
