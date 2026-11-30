package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FractionConversionEngineTest {
    private val engine = FractionConversionEngine()

    @Test fun convertsDecimalToReducedFraction() {
        val answer = engine.solve("Ubah 0,75 menjadi pecahan")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 3/4 (3/4)"))
    }

    @Test fun convertsDecimalToImproperAndMixedFraction() {
        val answer = engine.solve("1,25 menjadi pecahan")
        assertNotNull(answer)
        assertTrue(answer!!.contains("5/4"))
        assertTrue(answer.contains("1 1/4"))
    }

    @Test fun convertsFractionToDecimal() {
        val answer = engine.solve("Ubah 3/4 menjadi desimal")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 0,75"))
    }

    @Test fun marksRepeatingDecimalAsApproximation() {
        val answer = engine.solve("1/3 ke desimal")
        assertNotNull(answer)
        assertTrue(answer!!.contains("nilai pendekatan"))
    }

    @Test fun convertsMixedFractionToImproperFraction() {
        val answer = engine.solve("1 1/2 menjadi pecahan")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 3/2 (1 1/2)"))
    }

    @Test fun rejectsZeroDenominatorAndMalformedMixedFraction() {
        assertNull(engine.solve("1/0 menjadi desimal"))
        assertNull(engine.solve("1 3/2 menjadi pecahan"))
    }

    @Test fun ignoresUnrelatedText() {
        assertNull(engine.solve("Apa itu pecahan desimal?"))
    }
}
