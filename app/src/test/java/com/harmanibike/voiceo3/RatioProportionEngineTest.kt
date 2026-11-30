package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatioProportionEngineTest {
    private val engine = RatioProportionEngine()

    @Test fun simplifiesIntegerRatioAndExplainsGcd() {
        val answer = engine.solve("Sederhanakan perbandingan 8:12")
        assertNotNull(answer)
        assertTrue(answer!!.contains("FPB(8000000, 12000000) = 4000000"))
        assertTrue(answer.contains("Jawaban: perbandingan paling sederhana adalah 2:3"))
        assertTrue(answer.contains("⅔ (2/3)"))
    }

    @Test fun displaysOneToThreeAsOneThird() {
        val answer = engine.solve("Sederhanakan perbandingan 1:3")
        assertNotNull(answer)
        assertTrue(answer!!.contains("⅓ (1/3)"))
    }

    @Test fun solvesMissingFourthTerm() {
        val answer = engine.solve("Jika perbandingan 2:3 = 8:x, berapa x?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("x = 12"))
        assertTrue(answer.contains("Kalikan silang"))
    }

    @Test fun solvesMissingThirdTerm() {
        val answer = engine.solve("Perbandingan 2:3 = x:12, tentukan x")
        assertNotNull(answer)
        assertTrue(answer!!.contains("x = 8"))
    }

    @Test fun rejectsAmbiguousOrInvalidRatios() {
        assertNull(engine.solve("Perbandingan 2 dan 3"))
        assertNull(engine.solve("Sederhanakan perbandingan 0:0"))
        assertNull(engine.solve("Jika 0:3 = 2:x, berapa x?"))
    }
}
