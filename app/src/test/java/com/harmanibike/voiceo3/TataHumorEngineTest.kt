package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TataHumorEngineTest {
    @Test
    fun respondsWhenUserExplicitlyRequestsHumor() {
        assertNotNull(TataHumorEngine.respond("Tata, ceritakan lelucon dong"))
        assertNotNull(TataHumorEngine.respond("Ayo tebak-tebakan"))
    }

    @Test
    fun answersPlayfulQuestionWithLightHumor() {
        assertNotNull(TataHumorEngine.respond("Kamu pintar nggak?"))
    }

    @Test
    fun doesNotInterruptOrdinaryOrSeriousQuestions() {
        assertNull(TataHumorEngine.respond("Bagaimana cara memperbaiki rem sepeda?"))
        assertNull(TataHumorEngine.respond("Aku sedang sedih"))
    }

    @Test
    fun avoidsAddingHumorToDistressContext() {
        val answer = "Aku turut prihatin. Ceritakan jika kamu ingin didengarkan."
        assertEquals(answer, TataHumorEngine.addNaturalTouch(answer, "Aku sedang sedih"))
    }
}
