package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class QuestionUnderstandingEngineTest {
    private val engine = QuestionUnderstandingEngine()

    @Test fun identifiesIntentAndImportantNumbers() {
        val result = engine.analyze("Berapa 25 persen dari 200?")
        assertEquals(QuestionUnderstandingEngine.Intent.PERCENTAGE, result.intent)
        assertTrue(result.importantInformation.containsAll(listOf("25", "200", "persen")))
        assertTrue(result.suggestedMethod.contains("nilai dasar"))
        assertTrue(result.confidence >= 0.8)
    }

    @Test fun distinguishesGeometryAndUnitConversion() {
        assertEquals(QuestionUnderstandingEngine.Intent.GEOMETRY,
            engine.analyze("Hitung luas persegi dengan sisi 4 cm").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.UNIT_CONVERSION,
            engine.analyze("Ubah 2 km ke meter").intent)
    }

    @Test fun asksForClarificationWhenFollowUpHasNoReliableContext() {
        val result = engine.analyze("Contohnya bagaimana?")
        assertEquals(QuestionUnderstandingEngine.Intent.FOLLOW_UP, result.intent)
        assertNotNull(result.clarification)
        assertTrue(result.confidence < 0.5)
    }

    @Test fun admitsUnclearShortInputAndDoesNotGuess() {
        val result = engine.analyze("itu")
        assertEquals(QuestionUnderstandingEngine.Intent.UNCLEAR, result.intent)
        assertNotNull(result.clarification)
        assertEquals(0.35, result.confidence, 0.0)
    }

    @Test fun doesNotRequestClarificationForClearFactualQuestion() {
        val result = engine.analyze("Apa itu fotosintesis?")
        assertEquals(QuestionUnderstandingEngine.Intent.DEFINITION, result.intent)
        assertNull(result.clarification)
    }

    @Test fun recognizesEverydayGeneralQuestionForms() {
        assertEquals(QuestionUnderstandingEngine.Intent.FACTUAL_QUESTION,
            engine.analyze("Berapa umur matahari?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.HOW_TO,
            engine.analyze("Bagaimana cara merawat tanaman cabai?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.CAUSE_EFFECT,
            engine.analyze("Mengapa hujan bisa terjadi?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.COMPARISON,
            engine.analyze("Apa beda RAM dan penyimpanan?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.OPINION,
            engine.analyze("Menurutmu, apakah belajar offline itu berguna?").intent)
    }

    @Test fun recognizesRecommendationIntentSeparatelyFromOpinion() {
        assertEquals(QuestionUnderstandingEngine.Intent.RECOMMENDATION,
            engine.analyze("Rekomendasikan HP untuk kerja").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.RECOMMENDATION,
            engine.analyze("Apa rekomendasi laptop untuk sekolah?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.OPINION,
            engine.analyze("Menurutmu, apakah belajar offline itu berguna?").intent)
    }

    @Test fun distinguishesDateDayFromDateEventAndPersonIdentity() {
        assertEquals(QuestionUnderstandingEngine.Intent.DATE_DAY,
            engine.analyze("17 Agustus 1945 hari apa?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.DATE_EVENT,
            engine.analyze("Kapan Indonesia merdeka?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.PERSON_IDENTITY,
            engine.analyze("Siapa Thomas Alva Edison?").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.DEFINITION,
            engine.analyze("Thomas Alva Edison adalah").intent)
    }

    @Test fun asksForMissingComparisonTarget() {
        val result = engine.analyze("Bandingkan")
        assertEquals(QuestionUnderstandingEngine.Intent.COMPARISON, result.intent)
        assertNotNull(result.clarification)
    }

    @Test fun sanityCheckRejectsEmptyAndNonFiniteAnswers() {
        assertFalse(engine.isAnswerSane(null))
        assertFalse(engine.isAnswerSane("Hasilnya NaN"))
        assertFalse(engine.isAnswerSane("Infinity"))
        assertTrue(engine.isAnswerSane("Hasilnya 50"))
        assertTrue(engine.isAnswerSane("Rencananya perlu diperiksa dari kiri ke kanan."))
    }

    @Test fun exposesReasoningChecklist() {
        val result = engine.analyze("Hitung 8 tambah 5")
        assertEquals(5, result.reasoningSteps.size)
        assertTrue(result.reasoningSteps.last().contains("Periksa"))
    }
    @Test fun recognizesCommonLinearEquationForms() {
        assertEquals(QuestionUnderstandingEngine.Intent.EQUATION,
            engine.analyze("2x + 3 = 7").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.EQUATION,
            engine.analyze("x = 5").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.EQUATION,
            engine.analyze("5 - x = 2").intent)
    }

}
