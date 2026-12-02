package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class TataRecommendationTest {
    @Test
    fun recommendationExplainsCriteriaAndDoesNotInventBestProduct() {
        val answer = TataGenerativeEngine().respond("Rekomendasikan HP untuk kerja")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Kriteria yang sebaiknya diperiksa"))
        assertTrue(answer.contains("anggaran"))
        assertTrue(answer.contains("belum memiliki detail yang cukup"))
        assertFalse(answer.contains("produk terbaik adalah"))
    }

    @Test
    fun recommendationFollowUpStaysOnTheSameTopic() {
        val engine = TataGenerativeEngine()
        assertNotNull(engine.respond("Apa rekomendasi laptop untuk sekolah?"))
        val followUp = engine.respond("Rekomendasi lainnya?")
        assertNotNull(followUp)
        assertTrue(followUp!!.contains("rekomendasi"))
        assertTrue(followUp.contains("prioritas"))
    }

    @Test
    fun capturesRecommendationBudgetAndUsageFromFollowUp() {
        val engine = TataGenerativeEngine()
        val first = engine.respond("Rekomendasikan HP untuk kerja")
        assertNotNull(first)
        assertTrue(first!!.contains("anggaran maksimalnya"))

        val refined = engine.respond("Budget 3 juta, untuk kerja, baterai awet")
        assertNotNull(refined)
        assertTrue(refined!!.contains("Budget 3 juta"))
        assertTrue(refined.contains("baterai awet"))
        assertTrue(refined.contains("kandidat"))
    }

    @Test
    fun asksForCriteriaWhenRecommendationTopicIsMissing() {
        val answer = TataGenerativeEngine().respond("Berikan rekomendasi")
        assertNotNull(answer)
        assertTrue(answer!!.contains("kebutuhan Anda"))
    }
}
