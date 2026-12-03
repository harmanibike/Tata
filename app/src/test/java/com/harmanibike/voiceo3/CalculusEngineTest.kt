package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculusEngineTest {
    private val engine = CalculusEngine()

    @Test fun differentiatesPolynomial() {
        val answer = engine.solve("Turunan dari 3x^2 + 2x - 5")!!
        assertTrue(answer.contains("6x + 2"))
    }

    @Test fun integratesPolynomialAndAddsConstant() {
        val answer = engine.solve("Integral dari 6x + 2 dx")!!
        assertTrue(answer.contains("3x^2 + 2x + C"))
    }

    @Test fun differentiatesConstantToZero() {
        val answer = engine.solve("Turunan 12")!!
        assertTrue(answer.endsWith("= 0."))
    }

    @Test fun ignoresNonCalculusQuestion() {
        assertEquals(null, engine.solve("Rumus luas lingkaran"))
    }
}
