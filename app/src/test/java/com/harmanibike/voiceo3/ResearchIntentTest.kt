package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResearchIntentTest {
    @Test
    fun recognizesFactualQuestionsForAutomaticResearch() {
        assertTrue(ResearchIntent.isFactualQuestion("Apa fungsi freehub sepeda?"))
        assertTrue(ResearchIntent.isFactualQuestion("Apa penyebab demam berdarah?"))
        assertTrue(ResearchIntent.isFactualQuestion("Bagaimana cara kerja rem hidrolik?"))
    }

    @Test
    fun excludesCasualConversationAndDeviceCommands() {
        assertFalse(ResearchIntent.isFactualQuestion("Halo Tata"))
        assertFalse(ResearchIntent.isFactualQuestion("Terima kasih"))
        assertFalse(ResearchIntent.isFactualQuestion("Buka YouTube"))
    }

    @Test
    fun explicitSearchRemainsSeparateFromAutomaticResearch() {
        assertTrue(ResearchIntent.isExplicitWebSearch("Cari di internet tentang freehub"))
        assertFalse(ResearchIntent.isExplicitWebSearch("Apa fungsi freehub sepeda?"))
    }
}
