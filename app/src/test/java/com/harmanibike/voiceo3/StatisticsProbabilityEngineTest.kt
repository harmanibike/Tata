package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatisticsProbabilityEngineTest {
    private val engine = StatisticsProbabilityEngine()

    @Test fun calculatesMeanFromExplicitData() {
        val answer = engine.solve("Hitung rata-rata dari data 2, 4, 6, 8")
        assertNotNull(answer)
        assertTrue(answer!!.contains("5"))
    }

    @Test fun calculatesEvenMedianFromExplicitData() {
        val answer = engine.solve("Tentukan median data 2, 4, 6, 8")
        assertNotNull(answer)
        assertTrue(answer!!.contains("5"))
    }

    @Test fun findsMultipleModes() {
        val answer = engine.solve("Tentukan modus dari data 1, 1, 2, 2, 3")
        assertNotNull(answer)
        assertTrue(answer!!.contains("1, 2"))
    }

    @Test fun calculatesPopulationStandardDeviation() {
        val answer = engine.solve("Simpangan baku data 2, 4, 6")
        assertNotNull(answer)
        assertTrue(answer!!.contains("1,63"))
    }

    @Test fun calculatesDiceProbability() {
        val answer = engine.solve("Berapa peluang muncul angka genap pada sebuah dadu?")
        assertNotNull(answer)
        assertTrue(answer!!.contains("50"))
        assertTrue(answer.contains("1/2"))
    }

    @Test fun calculatesExplicitProbabilityAndRejectsInvalidValues() {
        val answer = engine.solve("Peluang 3 dari 10 kejadian")
        assertNotNull(answer)
        assertTrue(answer!!.contains("30"))
        assertTrue(engine.solve("Peluang 12 dari 10")!!.contains("Peluang harus"))
    }
}
