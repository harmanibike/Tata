package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinearEquationEngineTest {
    private val engine = LinearEquationEngine()

    @Test
    fun solvesTwoStepEquationWithExplanationAndCheck() {
        val answer = engine.solve("2x + 4 = 10")
        assertNotNull(answer)
        assertTrue(answer!!.contains("2x = 6"))
        assertTrue(answer.contains("x = 6 ÷ 2 = 3"))
        assertTrue(answer.contains("ruas kiri = 10, ruas kanan = 10"))
        assertTrue(answer.contains("Jawaban: x = 3"))
    }

    @Test
    fun solvesVariableOnBothSidesAndImplicitCoefficient() {
        assertTrue(engine.solve("2x = x + 4")!!.contains("Jawaban: x = 4"))
        assertTrue(engine.solve("x + 5 = 12")!!.contains("Jawaban: x = 7"))
        assertTrue(engine.solve("3x - 9 = 0")!!.contains("Jawaban: x = 3"))
    }

    @Test
    fun identifiesNoSolutionAndInfiniteSolutions() {
        assertTrue(engine.solve("x + 2 = x + 5")!!.contains("tidak memiliki solusi"))
        assertTrue(engine.solve("2x + 3 = 2x + 3")!!.contains("banyak solusi"))
    }

    @Test
    fun ignoresUnsupportedOrAmbiguousInput() {
        assertNull(engine.solve("2x + 4"))
        assertNull(engine.solve("x * x = 9"))
        assertNull(engine.solve("Siapa nilai x?"))
    }

    @Test
    fun solvesParenthesesAndFractionalLinearExpressions() {
        assertTrue(engine.solve("(2x + 4) / 2 = 8")!!.contains("Jawaban: x = 6"))
        assertTrue(engine.solve("2(x + 3) = 14")!!.contains("Jawaban: x = 4"))
        assertTrue(engine.solve("3(x - 2) + 1 = 10")!!.contains("Jawaban: x = 5"))
        assertTrue(engine.solve("x / 2 + 3 = 7")!!.contains("Jawaban: x = 8"))
    }

    @Test
    fun rejectsNonLinearAndDivisionByVariableExpressions() {
        assertNull(engine.solve("x * x = 9"))
        assertNull(engine.solve("1 / x = 2"))
        assertNull(engine.solve("(x + 1)(x - 1) = 0"))
    }

    @Test
    fun coordinatorRoutesLinearEquationQuestions() {
        val result = TataReasoningCoordinator().solveDeterministic("2x + 4 = 10")
        assertNotNull(result)
        println("DEBUG coordinator kind=${result!!.kind} answer=[${result.answer}]")
        assertTrue("Unexpected coordinator answer: ${result.answer}", result.answer.contains("x = 3"))
    }
}
