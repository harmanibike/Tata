package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeMatcherTest {
    private val entries = listOf(
        KnowledgeEntry(
            question = "Apa itu fotosintesis?",
            keywords = listOf("tumbuhan", "klorofil", "cahaya matahari"),
            answer = "Fotosintesis adalah proses tumbuhan membuat makanan dengan bantuan cahaya."
        ),
        KnowledgeEntry(
            question = "Bagaimana cara merawat rantai sepeda?",
            keywords = listOf("sepeda", "rantai", "pelumasan"),
            answer = "Bersihkan rantai, keringkan, lalu gunakan pelumas khusus rantai."
        )
    )

    @Test
    fun exactQuestionGetsHighestRank() {
        val result = KnowledgeMatcher.rank("Apa itu fotosintesis?", entries)
        assertEquals(1, result.size)
        assertEquals("Apa itu fotosintesis?", result.first().entry.question)
        assertEquals(100.0, result.first().score, 0.0)
    }

    @Test
    fun relevantKeywordsCanRetrieveApprovedKnowledge() {
        val result = KnowledgeMatcher.rank("cara pelumasan rantai sepeda", entries)
        assertTrue(result.isNotEmpty())
        assertEquals("Bagaimana cara merawat rantai sepeda?", result.first().entry.question)
    }

    @Test
    fun unrelatedOrVeryWeakQueriesDoNotReturnFacts() {
        assertTrue(KnowledgeMatcher.rank("resep rendang", entries).isEmpty())
        assertTrue(KnowledgeMatcher.rank("roda", entries).isEmpty())
    }

    @Test
    fun reviewedLearningAnswerCreatesUsefulLocalSearchTerms() {
        val keywords = LearningKeywordExtractor.extract(
            "Apa fungsi freehub sepeda?",
            "Freehub memakai mekanisme ratchet dan pawl untuk meneruskan kayuhan serta membuat roda meluncur."
        )
        assertTrue(keywords.contains("freehub"))
        assertTrue(keywords.contains("ratchet"))
        assertTrue(keywords.contains("pawl"))
        assertTrue(keywords.size <= 20)
        assertTrue(KnowledgeMatcher.rank(
            "Bagaimana mekanisme ratchet?",
            listOf(KnowledgeEntry("Apa fungsi freehub sepeda?", keywords, "Jawaban yang telah ditinjau."))
        ).isNotEmpty())
    }

    @Test
    fun keywordExtractorSkipsCommonWordsAndHonorsLimit() {
        val keywords = LearningKeywordExtractor.extract(
            "Apa itu sepeda?",
            "Sepeda adalah kendaraan untuk berolahraga dengan pedal dan rantai.",
            limit = 3
        )
        assertEquals(3, keywords.size)
        assertTrue("adalah" !in keywords)
        assertTrue("untuk" !in keywords)
    }

    @Test
    fun answerComposerDoesNotInventWhenThereIsNoMatch() {
        assertNull(KnowledgeAnswerComposer.compose("resep rendang", emptyList()))
    }

    @Test
    fun answerComposerUsesOnlySuppliedKnowledgeAnswers() {
        val answer = KnowledgeAnswerComposer.compose("fotosintesis", entries.take(1))
        assertEquals(entries.first().answer, answer)
    }
}

class HealthKnowledgeTest {
    @Test
    fun answersGeneralInfluenzaQuestionWithSafetyNote() {
        val answer = HealthKnowledge.answer("Apa itu influenza?")
        assertTrue(answer.orEmpty().contains("virus influenza"))
        assertTrue(answer.orEmpty().contains("bukan diagnosis"))
    }

    @Test
    fun doesNotRecommendAntibioticsForFlu() {
        val answer = HealthKnowledge.answer("Apakah antibiotik bisa menyembuhkan influenza?")
        assertTrue(answer.orEmpty().contains("tidak membunuh virus influenza"))
    }

    @Test
    fun urgentSymptomsReturnEmergencyGuidance() {
        val answer = HealthKnowledge.answer("Saya mengalami sesak napas")
        assertTrue(answer.orEmpty().contains("Segera hubungi layanan darurat"))
    }

    @Test
    fun unrelatedHealthQueryDoesNotGuess() {
        assertNull(HealthKnowledge.answer("Bagaimana memperbaiki freehub sepeda?"))
    }
}
