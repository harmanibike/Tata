package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BasicMathUnderstandingEngineTest {
    private val engine = BasicMathUnderstandingEngine()

    @Test fun solvesCommonFractionOfWholeInWords() {
        val answer = engine.solve("Berapa setengah dari 80?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("80 ÷ 2 = 40"))
        assertTrue(answer.contains("Jawaban: 40"))
    }

    @Test fun solvesNumericFractionOfWhole() {
        val answer = engine.solve("3/4 dari 80")
        assertNotNull(answer)
        assertTrue(answer!!.contains("80 ÷ 4 = 20"))
        assertTrue(answer.contains("20 × 3 = 60"))
        assertTrue(answer.contains("Jawaban: 60"))
    }

    @Test fun explainsAndChecksPerfectSquareRoot() {
        val answer = engine.solve("akar kuadrat dari 81")
        assertNotNull(answer)
        assertTrue(answer!!.contains("√81 = 9"))
        assertTrue(answer.contains("9 × 9 = 81"))
    }

    @Test fun rejectsInvalidFractionAndNegativeSquareRoot() {
        assertTrue(engine.solve("5/4 dari 80")!!.contains("Pecahan harus"))
        assertTrue(engine.solve("akar dari -9")!!.contains("tidak menghasilkan bilangan real"))
    }

    @Test fun leavesUnrelatedQuestionsToOtherEngines() {
        assertNull(engine.solve("Siapa penemu kalkulus?"))
        assertNull(engine.solve("125 + 25"))
    }
}
