package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PythagoreanEngineTest {
    private val engine = PythagoreanEngine()

    @Test fun explainsTheoremWithoutInventingMeasurements() {
        val answer = engine.solve("Jelaskan rumus Pythagoras")
        assertNotNull(answer)
        assertTrue(answer!!.contains("c² = a² + b²"))
        assertTrue(answer.contains("segitiga siku-siku"))
    }

    @Test fun calculatesHypotenuseFromTwoPerpendicularSides() {
        val answer = engine.solve("Segitiga siku-siku memiliki alas 3 cm dan tinggi 4 cm, cari sisi miring")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 5 cm"))
        assertTrue(answer.contains("c = √(a² + b²)"))
    }

    @Test fun calculatesMissingLegFromHypotenuseAndKnownLeg() {
        val answer = engine.solve("Sisi miring 13 cm dan alas 5 cm, cari tinggi dengan Pythagoras")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 12 cm"))
    }

    @Test fun rejectsInconsistentOrAmbiguousMeasurements() {
        assertNull(engine.solve("Pythagoras 3 cm dan 4 cm"))
        assertNull(engine.solve("Sisi miring 5 cm dan alas 8 cm, cari tinggi"))
    }

    @Test fun preservesDecimalComma() {
        val answer = engine.solve("Segitiga siku-siku alas 1,5 m dan tinggi 2 m, cari sisi miring")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Jawaban: 2,5 m"))
    }
    @Test fun showsActualSubstitutionAndVerificationForHypotenuse() {
        val answer = engine.solve("Segitiga siku-siku alas 3 cm dan tinggi 4 cm, cari sisi miring")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Diketahui: sisi siku-siku 3 cm dan 4 cm."))
        assertTrue(answer.contains("Pemeriksaan: 3² + 4² = 9 + 16 = 25 = 5²."))
    }

    @Test fun showsActualSubstitutionAndVerificationForMissingLeg() {
        val answer = engine.solve("Sisi miring 13 cm dan alas 5 cm, cari tinggi dengan Pythagoras")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Diketahui: sisi miring 13 cm dan sisi siku-siku 5 cm."))
        assertTrue(answer.contains("Pemeriksaan: 5² + 12² = 25 + 144 = 169 = 13²."))
    }

}
