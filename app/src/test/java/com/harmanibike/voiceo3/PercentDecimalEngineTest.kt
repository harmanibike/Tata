package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PercentDecimalEngineTest {
    private val engine = PercentDecimalEngine()

    @Test
    fun calculatesPercentageOfWholeWithSteps() {
        val answer = engine.solve("25% dari 200")
        assertNotNull(answer)
        assertTrue(answer!!.contains("25% ÷ 100 = 0,25"))
        assertTrue(answer.contains("Jawaban: 50"))
    }

    @Test
    fun calculatesWhatPercentPartIsOfWhole() {
        val answer = engine.solve("Berapa persen 20 dari 80?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 25%"))
    }

    @Test
    fun convertsDecimalCommaToPercentage() {
        val answer = engine.solve("Ubah 0,75 menjadi persen")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 75%"))
    }

    @Test
    fun convertsPercentageToDecimal() {
        val answer = engine.solve("Ubah 12,5% menjadi desimal")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 0,125"))
    }

    @Test
    fun handlesZeroWholeWithoutDivision() {
        val answer = engine.solve("berapa persen 5 dari 0")
        assertNotNull(answer)
        assertTrue(answer!!.contains("keseluruhan adalah nol"))
    }

    @Test
    fun ignoresUnsupportedText() {
        assertTrue(engine.solve("jelaskan sejarah matematika") == null)
    }
}
