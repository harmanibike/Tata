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
        assertTrue(answer.contains("anggaran maksimalnya"))
        assertFalse(answer.contains("produk terbaik adalah"))
    }

    @Test
    fun recommendationFollowUpStaysOnTheSameTopic() {
        val engine = TataGenerativeEngine()
        assertNotNull(engine.respond("Apa rekomendasi laptop untuk sekolah?"))
        val followUp = engine.respond("Rekomendasi lainnya?")
        assertNotNull(followUp)
        assertTrue(followUp!!.contains("rekomendasi"))
        assertTrue(followUp.contains("anggaran maksimalnya"))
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
    fun newPlanningRequestIsNotMistakenForRecommendationDetails() {
        val engine = TataGenerativeEngine()
        assertNotNull(engine.respond("Rekomendasikan HP untuk kerja"))
        val plan = engine.respond("Buatkan rencana belajar Kotlin")
        assertNotNull(plan)
        assertTrue(plan!!.contains("susun langkah awal"))
    }

    @Test
    fun recommendationShowsOrderedTradeoffOptionsAndChecksPriority() {
        val engine = TataGenerativeEngine()
        assertNotNull(engine.respond("Rekomendasikan HP"))
        val answer = engine.respond("Budget 3 juta, untuk kerja, baterai awet")
        assertNotNull(answer)
        assertTrue(answer!!.contains("Opsi hemat"))
        assertTrue(answer.contains("Opsi seimbang"))
        assertTrue(answer.contains("Opsi fokus prioritas"))
        assertTrue(answer.contains("daya tahan baterai"))
        assertTrue(answer.contains("Apakah daya tahan baterai memang prioritas utama"))
        assertTrue(answer.contains("kelebihan"))
        assertTrue(answer.contains("kekurangannya"))
    }

    @Test
    fun asksForCriteriaWhenRecommendationTopicIsMissing() {
        val answer = TataGenerativeEngine().respond("Berikan rekomendasi")
        assertNotNull(answer)
        assertTrue(answer!!.contains("kebutuhan Anda"))
    }
}
