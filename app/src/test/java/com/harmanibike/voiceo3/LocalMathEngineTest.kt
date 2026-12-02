package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class LocalMathEngineTest {
    @Test fun calculatesWithOperatorPrecedenceAndSteps() {
        val result = LocalMathEngine.answer("Hitung 2 + 3 * 4")!!
        assertTrue(result.contains("14"))
        assertTrue(result.contains("Langkah penyelesaian"))
    }
    @Test fun calculatesParenthesesAndPower() {
        assertTrue(LocalMathEngine.answer("berapa hasil (2 + 3)^2")!!.contains("25"))
    }
    @Test fun calculatesDecimalDivision() {
        val result = LocalMathEngine.answer("hitung 7 / 2")!!
        assertTrue(result.contains("3,5") || result.contains("3.5"))
    }
    @Test fun solvesSimpleLinearEquation() {
        assertTrue(LocalMathEngine.answer("Selesaikan 2x + 3 = 7")!!.contains("x = 2"))
    }
    @Test fun solvesEquationWithImplicitCoefficientAndVariableOnBothSides() {
        val result = LocalMathEngine.answer("Selesaikan 3x + 2 = x + 8")!!
        assertTrue(result.contains("x = 3"))
    }
    @Test fun answersAreaAndVolumeFormulaRequestsWithoutTheWordRumus() {
        assertTrue(LocalMathEngine.answer("berapa luas lingkaran")!!.contains("Keliling"))
        assertTrue(LocalMathEngine.answer("volume kubus")!!.contains("s^3"))
        assertTrue(LocalMathEngine.answer("volume tabung")!!.contains("pi") || LocalMathEngine.answer("volume tabung")!!.contains("π"))
    }
    @Test fun asksForSpecificTopicWhenFormulaRequestIsBroad() {
        val result = LocalMathEngine.answer("Rumus matematika")!!
        assertTrue(result.contains("Pilih materi"))
        assertTrue(result.contains("Geometri"))
    }
    @Test fun ignoresOrdinaryQuestions() {
        assertNull(LocalMathEngine.answer("siapa presiden pertama Indonesia"))
    }
    @Test fun calculatesCircleAreaWhenQuestionProvidesDiameter() {
        val result = LocalMathEngine.answer("Jika sebuah lingkaran berdiameter 28 maka luasnya adalah")!!
        assertTrue(result.contains("jari-jari = 14"))
        assertTrue(result.contains("Jawaban: 615,7521601"))
        assertFalse(result.contains("**Rumus lingkaran**"))
    }
    @Test fun returnsGeometryFormula() {
        assertTrue(LocalMathEngine.answer("rumus lingkaran")!!.contains("Luas"))
    }
}
