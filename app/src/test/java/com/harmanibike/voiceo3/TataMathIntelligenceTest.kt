package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TataMathIntelligenceTest {
    private val engine = TataMathIntelligence()

    @Test fun centralEngineRoutesCalculusAndPreservesAnswerCategory() {
        val answer = engine.solveDetailed("Turunan dari 3x^2 + 2x - 5")
        assertEquals(TataMathIntelligence.AnswerType.MATH_EXPLANATION, answer?.type)
        assertTrue(answer?.text.orEmpty().contains("6x + 2"))
    }

    @Test fun centralEnginePreservesArithmeticWorkingSteps() {
        val answer = engine.solveDetailed("Hitung 2 + 3 * 4")
        assertEquals(TataMathIntelligence.AnswerType.CALCULATION, answer?.type)
        assertTrue(answer?.text.orEmpty().contains("Langkah penyelesaian"))
        assertTrue(answer?.text.orEmpty().contains("14"))
    }
    @Test fun centralEngineRoutesCalculusBeforeGenericArithmetic() {
        val answer = engine.solveDetailed("Turunan dari 3x^2 + 2x - 5")
        assertEquals(TataMathIntelligence.AnswerType.MATH_EXPLANATION, answer?.type)
        assertTrue(answer?.text.orEmpty().contains("Turunan"))
    }

}
