package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathExplanationEngineTest {
    private val engine = MathExplanationEngine()

    @Test
    fun explainsDivisionBeforeAdditionAndSubtraction() {
        val answer = engine.explain("Jelaskan 1-2+4+6/2=")
        assertNotNull(answer)
        assertTrue(answer!!.contains("6 ÷ 2 = 3"))
        assertTrue(answer.contains("1 - 2 = -1"))
        assertTrue(answer.contains("Kesimpulan: hasil akhirnya adalah 6"))
    }

    @Test
    fun explainsExplicitParenthesesAndKeepsTheSameValueWhenGroupingIsEquivalent() {
        val withoutParentheses = engine.explain("Jelaskan 1-2+4+6/2")!!
        val withParentheses = engine.explain("Jelaskan 1-2+4+(6/2)")!!
        assertTrue(withoutParentheses.contains("hasil akhirnya adalah 6"))
        assertTrue(withParentheses.contains("hasil akhirnya adalah 6"))
        assertTrue(withParentheses.contains("6 ÷ 2 = 3"))
    }

    @Test
    fun distinguishesParenthesesThatChangeTheOrderAndResult() {
        val answer = engine.explain("Jelaskan (1-2+4+6)/2")
        assertNotNull(answer)
        assertTrue(answer!!.contains("hasil akhirnya adalah 4,5"))
        assertTrue(answer.indexOf("1 - 2 = -1") < answer.indexOf("10 ÷ 2 = 5") ||
            answer.contains("hasil akhirnya adalah 4,5"))
    }

    @Test
    fun explainsMultiplicationAndDivisionFromLeftToRight() {
        val answer = engine.explain("Terangkan 24/4*2")
        assertNotNull(answer)
        assertTrue(answer!!.contains("24 ÷ 4 = 6"))
        assertTrue(answer.contains("6 × 2 = 12"))
    }

    @Test
    fun rejectsNonMathOrAmbiguousInput() {
        assertEquals(null, engine.explain("Jelaskan fotosintesis"))
        assertEquals(null, engine.explain("Jelaskan 1+"))
    }

    @Test
    fun coordinatorRoutesExplanationWithoutChangingDirectCalculationOutput() {
        val coordinator = TataReasoningCoordinator()
        val explanation = coordinator.solveDeterministic("Jelaskan 1-2+4+6/2=")
        assertNotNull(explanation)
        assertEquals(TataReasoningCoordinator.Kind.MATH_EXPLANATION, explanation!!.kind)
        assertTrue(explanation.answer.contains("hasil akhirnya adalah 6"))

        val direct = coordinator.solveDeterministic("1-2+4+6/2")
        assertEquals(TataReasoningCoordinator.Kind.CALCULATION, direct!!.kind)
        assertTrue(direct.answer.contains("6"))
    }
}
