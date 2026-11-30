package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberTheoryEngineTest {
    private val engine = NumberTheoryEngine()

    @Test
    fun explainsGreatestCommonDivisorUsingEuclid() {
        val answer = engine.solve("FPB dari 12 dan 18")
        assertNotNull(answer)
        assertTrue(answer!!.contains("18 = (18 ÷ 12) × 1 + 6"))
        assertTrue(answer.contains("FPB(12, 18) = 6"))
    }

    @Test
    fun explainsLeastCommonMultipleUsingGcd() {
        val answer = engine.solve("KPK dari 6 dan 8")
        assertNotNull(answer)
        assertTrue(answer!!.contains("FPB"))
        assertTrue(answer.contains("KPK = (6 ÷ 2) × 8 = 24"))
        assertTrue(answer.contains("KPK(6, 8) = 24"))
    }

    @Test
    fun acceptsFullIndonesianNamesAndReversedOrder() {
        assertTrue(engine.solve("faktor persekutuan terbesar 36 dan 24")!!.contains("FPB(36, 24) = 12"))
        assertTrue(engine.solve("kelipatan persekutuan terkecil 8 dan 6")!!.contains("KPK(8, 6) = 24"))
    }

    @Test
    fun rejectsAmbiguousOrInvalidInputs() {
        assertNull(engine.solve("FPB dari 12"))
        assertNull(engine.solve("FPB dan KPK dari 12 dan 18"))
        assertTrue(engine.solve("FPB dari 0 dan 18")!!.contains("bilangan bulat positif"))
    }

    @Test
    fun coordinatorRoutesNumberTheoryQuestions() {
        val result = TataReasoningCoordinator().solveDeterministic("KPK dari 6 dan 8")
        assertNotNull(result)
        assertTrue(result!!.answer.contains("KPK(6, 8) = 24"))
    }
}
